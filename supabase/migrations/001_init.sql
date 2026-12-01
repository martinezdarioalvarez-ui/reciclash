-- =====================================================================================
-- RECICLASH · Migración inicial
-- Pega este archivo completo en Supabase → SQL Editor → New query → Run.
-- Está pensado para ejecutarse UNA sola vez en un proyecto nuevo.
-- =====================================================================================


-- =====================================================================================
-- 1. CONFIGURACIÓN EDITABLE (puntos, niveles y bonus)
--    Cámbiala desde Supabase → Table Editor sin tocar la app.
-- =====================================================================================

-- Puntos que gana el usuario por cada pieza de cada material.
-- Para agregar un material nuevo basta con insertar una fila: la app lo muestra sola.
create table public.material_points (
  material   text primary key,                       -- código interno (sin espacios ni acentos)
  label      text    not null,                       -- nombre que ve el usuario
  points     integer not null check (points >= 0),   -- puntos por pieza
  sort_order integer not null default 0              -- orden en la lista de la app
);

insert into public.material_points (material, label, points, sort_order) values
  ('plastico',     'Plástico',        10, 1),
  ('vidrio',       'Vidrio',          12, 2),
  ('papel_carton', 'Papel / cartón',   8, 3),
  ('metal',        'Metal',           15, 4),
  ('organico',     'Orgánico',         5, 5),
  ('electronico',  'Electrónico',     25, 6),
  ('otro',         'Otro',             5, 7);

-- Umbrales de nivel: el usuario está en el nivel más alto cuyo min_points ya alcanzó.
-- IMPORTANTE: debe existir siempre un nivel con min_points = 0.
create table public.levels (
  level      integer primary key check (level >= 1),
  min_points integer not null unique check (min_points >= 0)
);

insert into public.levels (level, min_points) values
  (1, 0),
  (2, 100),
  (3, 250),
  (4, 500),
  (5, 1000);

-- Bonus diario para "Puntos de Clase": el 1er escaneo del día da +8, el 2º +4, el 3º +2
-- y los siguientes 0. Se puede cambiar o agregar filas (p. ej. scan_number 4 → +1).
create table public.daily_bonus_rules (
  scan_number integer primary key check (scan_number >= 1),
  bonus       integer not null check (bonus >= 0)
);

insert into public.daily_bonus_rules (scan_number, bonus) values
  (1, 8),
  (2, 4),
  (3, 2);

-- Ajustes generales (una sola fila).
create table public.app_settings (
  id         boolean primary key default true check (id),            -- garantiza una sola fila
  bonus_goal integer not null default 100 check (bonus_goal > 0),    -- meta de la barra de bonus
  timezone   text    not null default 'America/Mexico_City'          -- define cuándo empieza "el día"
);

insert into public.app_settings default values;


-- =====================================================================================
-- 2. PERFILES
-- =====================================================================================

create table public.profiles (
  id          uuid primary key references auth.users (id) on delete cascade,
  username    text not null unique check (username ~ '^[a-z0-9_.]{3,20}$'),
  full_name   text not null check (char_length(full_name) between 1 and 100),
  role        text not null default 'alumno' check (role in ('alumno', 'profesor')),
  career      text check (career is null or char_length(career) <= 100),
  grade_group text check (grade_group is null or char_length(grade_group) <= 30),
  avatar_url  text,
  created_at  timestamptz not null default now()
);

-- Crea el perfil automáticamente cuando alguien se registra, con los datos que la app
-- manda en el registro (raw_user_meta_data). Si falta el nombre de usuario, el registro
-- falla a propósito: no se inventan datos.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  meta jsonb;
begin
  meta := coalesce(new.raw_user_meta_data, '{}'::jsonb);
  insert into public.profiles (id, username, full_name, role, career, grade_group)
  values (
    new.id,
    lower(trim(meta ->> 'username')),
    trim(meta ->> 'full_name'),
    case when meta ->> 'role' = 'profesor' then 'profesor' else 'alumno' end,
    nullif(trim(meta ->> 'career'), ''),
    nullif(trim(meta ->> 'grade_group'), '')
  );
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Permite a la pantalla de registro avisar "nombre de usuario ocupado" antes de crear la
-- cuenta. Solo responde sí/no: no expone ningún otro dato de los perfiles.
create or replace function public.username_available(p_username text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select not exists (
    select 1 from public.profiles where username = lower(trim(p_username))
  );
$$;

revoke all on function public.username_available(text) from public;
grant execute on function public.username_available(text) to anon, authenticated;


-- =====================================================================================
-- 3. ESCANEOS
-- =====================================================================================

create table public.scans (
  id           uuid primary key default gen_random_uuid(),
  user_id      uuid not null default auth.uid() references public.profiles (id) on delete cascade,
  material     text not null references public.material_points (material),
  description  text check (description is null or char_length(description) <= 120),
  quantity     integer not null default 1 check (quantity between 1 and 50),
  weight_grams numeric(10, 2) check (weight_grams is null or weight_grams > 0),
  points       integer not null default 0,
  image_path   text,          -- ruta de la foto en Storage (bucket scan-images)
  created_at   timestamptz not null default now()
);

create index scans_user_created_idx on public.scans (user_id, created_at desc);

-- Antes de guardar un escaneo, el SERVIDOR decide el usuario, la fecha y los puntos.
-- Así nadie puede mandarse puntos de más ni escaneos a nombre de otro desde la app.
create or replace function public.set_scan_points()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  per_item integer;
begin
  new.user_id    := auth.uid();
  new.created_at := now();

  select mp.points into per_item
  from public.material_points mp
  where mp.material = new.material;

  if per_item is null then
    raise exception 'Material desconocido: %', new.material using errcode = '23503';
  end if;

  -- La foto debe estar dentro de la carpeta del propio usuario
  if new.image_path is not null and new.image_path not like (auth.uid()::text || '/%') then
    raise exception 'La foto no pertenece al usuario' using errcode = '42501';
  end if;

  new.points := per_item * new.quantity;
  return new;
end;
$$;

create trigger scans_set_points
  before insert on public.scans
  for each row execute function public.set_scan_points();


-- =====================================================================================
-- 4. PROGRESO DEL USUARIO (vista)
--    Se calcula al momento a partir de los escaneos reales, así nunca se desincroniza.
-- =====================================================================================

create or replace view public.user_progress
with (security_invoker = true)   -- respeta el RLS: cada usuario solo ve su propia fila
as
with settings as (
  select bonus_goal, timezone from public.app_settings limit 1
),
totals as (
  select p.id                           as user_id,
         count(s.id)::int               as total_scans,
         coalesce(sum(s.points), 0)::int as total_points
  from public.profiles p
  left join public.scans s on s.user_id = p.id
  group by p.id
),
numbered as (   -- número de escaneo dentro de cada día (1º, 2º, 3º...)
  select s.user_id,
         row_number() over (
           partition by s.user_id, (s.created_at at time zone st.timezone)::date
           order by s.created_at
         ) as scan_number
  from public.scans s
  cross join settings st
),
bonus as (
  select n.user_id, coalesce(sum(r.bonus), 0)::int as raw_bonus
  from numbered n
  join public.daily_bonus_rules r on r.scan_number = n.scan_number
  group by n.user_id
),
by_material as (
  select x.user_id,
         jsonb_agg(
           jsonb_build_object('material', mp.material, 'label', mp.label,
                              'count', x.scan_count, 'points', x.points_sum)
           order by mp.sort_order
         ) as items
  from (
    select user_id, material, count(*)::int as scan_count, sum(points)::int as points_sum
    from public.scans
    group by user_id, material
  ) x
  join public.material_points mp on mp.material = x.material
  group by x.user_id
)
select
  t.user_id,
  t.total_scans,
  t.total_points,
  cur.level                    as level,
  cur.min_points               as level_min_points,
  nxt.level                    as next_level,
  nxt.min_points               as next_level_min_points,
  case when nxt.min_points is null then 0
       else nxt.min_points - t.total_points end            as points_to_next_level,
  least(coalesce(b.raw_bonus, 0), st.bonus_goal)            as bonus_points,
  st.bonus_goal,
  coalesce(bm.items, '[]'::jsonb)                           as scans_by_material
from totals t
cross join settings st
left join lateral (
  select l.level, l.min_points from public.levels l
  where l.min_points <= t.total_points
  order by l.min_points desc limit 1
) cur on true
left join lateral (
  select l.level, l.min_points from public.levels l
  where l.min_points > t.total_points
  order by l.min_points asc limit 1
) nxt on true
left join bonus b        on b.user_id  = t.user_id
left join by_material bm on bm.user_id = t.user_id;


-- =====================================================================================
-- 5. SEGURIDAD: Row Level Security (cada usuario solo lee y escribe lo suyo)
-- =====================================================================================

alter table public.material_points   enable row level security;
alter table public.levels            enable row level security;
alter table public.daily_bonus_rules enable row level security;
alter table public.app_settings      enable row level security;
alter table public.profiles          enable row level security;
alter table public.scans             enable row level security;

-- Permisos base: los visitantes sin sesión (anon) no ven ninguna tabla.
revoke all on public.material_points, public.levels, public.daily_bonus_rules,
              public.app_settings, public.profiles, public.scans, public.user_progress
  from anon;

grant select on public.material_points, public.levels, public.daily_bonus_rules,
               public.app_settings to authenticated;
grant select on public.profiles, public.user_progress to authenticated;
grant select, insert on public.scans to authenticated;

-- Del perfil, el usuario solo puede editar estos campos (nunca su rol ni su username).
revoke update on public.profiles from authenticated;
grant update (full_name, career, grade_group, avatar_url) on public.profiles to authenticated;

-- Configuración: cualquier usuario con sesión puede leerla; nadie puede modificarla desde la app
-- (se edita desde el panel de Supabase).
create policy "Leer puntos por material" on public.material_points
  for select to authenticated using (true);
create policy "Leer niveles" on public.levels
  for select to authenticated using (true);
create policy "Leer reglas de bonus" on public.daily_bonus_rules
  for select to authenticated using (true);
create policy "Leer ajustes" on public.app_settings
  for select to authenticated using (true);

-- Perfiles: cada quien ve y edita solo el suyo. El alta la hace el trigger de registro.
create policy "Ver mi perfil" on public.profiles
  for select to authenticated using ((select auth.uid()) = id);
create policy "Editar mi perfil" on public.profiles
  for update to authenticated
  using ((select auth.uid()) = id)
  with check ((select auth.uid()) = id);

-- Escaneos: cada quien ve y crea solo los suyos. No se pueden editar ni borrar desde la app
-- para que el conteo de residuos sea confiable.
create policy "Ver mis escaneos" on public.scans
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "Registrar mis escaneos" on public.scans
  for insert to authenticated with check ((select auth.uid()) = user_id);


-- =====================================================================================
-- 6. STORAGE: fotos de los escaneos
--    Bucket privado; cada usuario sube y ve solo su carpeta: scan-images/<su id>/archivo.jpg
-- =====================================================================================

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('scan-images', 'scan-images', false, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

create policy "Subir mis fotos de escaneos" on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'scan-images'
    and (storage.foldername(name))[1] = (select auth.uid())::text
  );

create policy "Ver mis fotos de escaneos" on storage.objects
  for select to authenticated
  using (
    bucket_id = 'scan-images'
    and (storage.foldername(name))[1] = (select auth.uid())::text
  );

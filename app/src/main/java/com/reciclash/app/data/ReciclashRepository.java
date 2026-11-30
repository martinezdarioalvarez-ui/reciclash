package com.reciclash.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.reciclash.app.domain.BonusCalculator;
import com.reciclash.app.model.ContainerPoint;
import com.reciclash.app.model.HistoryItem;
import com.reciclash.app.model.ProfessorData;
import com.reciclash.app.model.RedeemedStudent;
import com.reciclash.app.model.Role;
import com.reciclash.app.model.ScanResult;
import com.reciclash.app.model.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Fuente única de datos de la app. Igual que el objeto {@code state} del HTML original,
 * todo vive en memoria: no hay servidor, base de datos ni persistencia. Al cerrar la app
 * los datos vuelven a sus valores iniciales.
 *
 * <p>Los métodos que modifican el estado deben llamarse desde el hilo principal.</p>
 */
public final class ReciclashRepository {

    /** Proveedor de la fecha de hoy (se reemplaza en las pruebas). */
    public interface DateProvider {
        @NonNull String today();
    }

    // Datos del resultado fijo del escáner simulado
    private static final String SCAN_ITEM = "Botella de Plástico PET";
    private static final String SCAN_TYPE = "Plástico Reciclable";
    private static final String SCAN_DATE = "Hace un momento";
    private static final int REDEEM_POINTS = 100;

    private static volatile ReciclashRepository instance;

    private final Random random;
    private final DateProvider dateProvider;

    private final User user;
    private final ProfessorData professorData;
    private final List<RedeemedStudent> redeemedStudents;
    private final List<ContainerPoint> containers;

    private final MutableLiveData<User> userLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<RedeemedStudent>> redeemedLiveData = new MutableLiveData<>();

    @NonNull
    public static ReciclashRepository getInstance() {
        if (instance == null) {
            synchronized (ReciclashRepository.class) {
                if (instance == null) {
                    instance = new ReciclashRepository(new Random(), () ->
                            new SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-MX")).format(new Date()));
                }
            }
        }
        return instance;
    }

    @VisibleForTesting
    public ReciclashRepository(@NonNull Random random, @NonNull DateProvider dateProvider) {
        this.random = random;
        this.dateProvider = dateProvider;

        // --- Datos iniciales (idénticos a la simulación HTML) ---
        user = new User(
                "",
                Role.ALUMNO,
                "Carlos Mendoza",
                "Ingeniería en Sistemas",
                "4° \"B\"",
                120,
                64,  // bonus actual sobre 100
                2,   // ya hizo 2 escaneos hoy (+8, +4): el siguiente da +2
                Arrays.asList(
                        new HistoryItem("Botella PET", "Plástico", 10, 8, "Hoy, 10:30 AM"),
                        new HistoryItem("Lata de Aluminio", "Metal", 10, 4, "Ayer, 03:15 PM")));

        professorData = new ProfessorData("Ingeniería y Tecnologías", "c.profesor@reciclash.edu");

        redeemedStudents = new ArrayList<>(Arrays.asList(
                new RedeemedStudent("REC-2026-001", "Ana Sofía Pérez", "Ing. Industrial", "3° A", "04/11/2026", 100),
                new RedeemedStudent("REC-2026-042", "Luis Fernando Gómez", "Ing. Sistemas", "4° B", "03/11/2026", 100)));

        containers = Collections.unmodifiableList(Arrays.asList(
                new ContainerPoint("A", "Edificio A - Plásticos y PET",
                        "Camina 30m al norte, junto a la cafetería central."),
                new ContainerPoint("B", "Edificio B - Orgánicos y Papel",
                        "Camina 50m cruzando la plaza principal."),
                new ContainerPoint("LIB", "Biblioteca Central - Electrónicos y Cartón",
                        "A 20m de la entrada principal de biblioteca.")));

        publishUser();
        publishRedeemed();
    }

    // ---------------------------------------------------------------------------------------------
    // Lectura
    // ---------------------------------------------------------------------------------------------

    @NonNull
    public LiveData<User> getUser() {
        return userLiveData;
    }

    @NonNull
    public LiveData<List<RedeemedStudent>> getRedeemedStudents() {
        return redeemedLiveData;
    }

    @NonNull
    public ProfessorData getProfessorData() {
        return professorData;
    }

    @NonNull
    public List<ContainerPoint> getContainers() {
        return containers;
    }

    // ---------------------------------------------------------------------------------------------
    // Acciones
    // ---------------------------------------------------------------------------------------------

    /**
     * Inicio de sesión simulado: guarda el usuario escrito y el rol elegido.
     * Si el usuario viene vacío se usa un nombre por defecto según el rol (igual que el HTML).
     *
     * @return el nombre que se muestra en el mensaje de bienvenida
     */
    @NonNull
    public String login(@NonNull String usernameInput, @NonNull Role role) {
        String username = usernameInput.isEmpty()
                ? (role == Role.ALUMNO ? "Carlos M." : "Dr. Roberto")
                : usernameInput;
        user.setUsername(username);
        user.setRole(role);
        publishUser();
        return username;
    }

    /**
     * Registra un residuo escaneado: +10 EXP, bonus según la regla +8/+4/+2/0 (con tope de 100)
     * y lo agrega al inicio del historial.
     */
    @NonNull
    public ScanResult registerScan() {
        int bonusEarned = BonusCalculator.bonusForScan(user.getScannedCountToday());

        user.setScannedCountToday(user.getScannedCountToday() + 1);
        user.setExpPoints(user.getExpPoints() + BonusCalculator.EXP_PER_SCAN);
        user.setBonusPoints(BonusCalculator.addBonus(user.getBonusPoints(), bonusEarned));
        user.addHistoryFirst(new HistoryItem(SCAN_ITEM, SCAN_TYPE, BonusCalculator.EXP_PER_SCAN,
                bonusEarned, SCAN_DATE));
        publishUser();

        return new ScanResult(SCAN_ITEM, BonusCalculator.EXP_PER_SCAN, bonusEarned);
    }

    /**
     * Canje simulado del QR por parte del profesor: el bonus del alumno vuelve a 0 y el alumno
     * se agrega al principio de la lista de canjes del profesor.
     */
    @NonNull
    public RedeemedStudent redeemBonus() {
        user.setBonusPoints(0);
        RedeemedStudent redeemed = new RedeemedStudent(
                "REC-2026-" + (100 + random.nextInt(900)),
                user.getName(),
                user.getCareer(),
                user.getGradeGroup(),
                dateProvider.today(),
                REDEEM_POINTS);
        redeemedStudents.add(0, redeemed);
        publishUser();
        publishRedeemed();
        return redeemed;
    }

    // ---------------------------------------------------------------------------------------------
    // Publicación de cambios (siempre copias, para que la UI no modifique el estado)
    // ---------------------------------------------------------------------------------------------

    private void publishUser() {
        userLiveData.setValue(user.copy());
    }

    private void publishRedeemed() {
        redeemedLiveData.setValue(Collections.unmodifiableList(new ArrayList<>(redeemedStudents)));
    }
}

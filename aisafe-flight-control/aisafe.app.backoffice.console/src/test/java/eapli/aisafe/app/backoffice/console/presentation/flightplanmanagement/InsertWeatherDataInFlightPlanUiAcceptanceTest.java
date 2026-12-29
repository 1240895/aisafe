package eapli.aisafe.app.backoffice.console.presentation.flightplanmanagement;

import eapli.aisafe.aircontrolmanagement.domain.AirControlArea;
import eapli.aisafe.aircontrolmanagement.domain.AirControlAreaCode;
import eapli.aisafe.aircontrolmanagement.domain.GeoBoundary;
import eapli.aisafe.flightplanmanagement.application.InsertWeatherDataInFlightPlanController;
import eapli.aisafe.flightplanmanagement.domain.FlightPlan;
import eapli.aisafe.flightplanmanagement.domain.FlightPlanId;
import eapli.aisafe.flightplanmanagement.domain.FlightPlanStatus;
import eapli.aisafe.generic.domain.PhoneNumber;
import eapli.aisafe.generic.domain.TimePeriod;
import eapli.aisafe.generic.domain.UserName;
import eapli.aisafe.persistence.impl.inmemory.InMemoryFlightPlanRepository;
import eapli.aisafe.persistence.impl.inmemory.InMemoryWeatherDataRepository;
import eapli.aisafe.pilotmanagement.domain.Pilot;
import eapli.aisafe.usermanagement.application.AuthService;
import eapli.aisafe.usermanagement.domain.Email;
import eapli.aisafe.usermanagement.domain.Role;
import eapli.aisafe.usermanagement.domain.User;
import eapli.aisafe.usermanagement.repositories.UserRepository;
import eapli.aisafe.weather.domain.Humidity;
import eapli.aisafe.weather.domain.Pressure;
import eapli.aisafe.weather.domain.Temperature;
import eapli.aisafe.weather.domain.WeatherData;
import eapli.aisafe.weather.domain.WindDirection;
import eapli.aisafe.weather.domain.WindSpeed;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UI acceptance tests for US082.
 *
 * <p>The tests verify the console flow that lets a Pilot associate an existing
 * weather data record with one of their flight plans.</p>
 */
class InsertWeatherDataInFlightPlanUiAcceptanceTest {

    private final PrintStream originalOut = System.out;
    private final java.io.InputStream originalIn = System.in;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(new InMemoryUserRepository());
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(originalOut);
        System.setIn(originalIn);
        authService.logout();
    }

    @Test
    void us082InsertWeatherDataShouldPrintSuccessAndAssociatedRecordCount() {
        WeatherData weatherData = weatherData(1L);
        TestFlightPlan updatedPlan = new TestFlightPlan(
                "FP-US082-1",
                "LIS",
                "OPO",
                FlightPlanStatus.DRAFT,
                List.of(weatherData));

        CapturingInsertWeatherDataController controller =
                new CapturingInsertWeatherDataController(authService);
        controller.flightPlans = List.of(updatedPlan);
        controller.weatherData = List.of(weatherData);
        controller.updatedPlan = updatedPlan;

        InsertWeatherDataInFlightPlanUI ui = new InsertWeatherDataInFlightPlanUI(controller);

        ConsoleResult console = runUiWithInput(
                "FP-US082-1\n1\n",
                ui::show);

        assertEquals("FP-US082-1", controller.capturedFlightPlanId);
        assertEquals(1L, controller.capturedWeatherDataId);
        assertTrue(console.output.contains("Your flight plans:"));
        assertTrue(console.output.contains("Available weather data:"));
        assertTrue(console.output.contains("Weather data added successfully."));
        assertTrue(console.output.contains("Flight plan status: DRAFT"));
        assertTrue(console.output.contains("Associated weather records: 1"));
    }

    @Test
    void us082InsertWeatherDataShouldRejectNonNumericWeatherDataId() {
        CapturingInsertWeatherDataController controller =
                new CapturingInsertWeatherDataController(authService);
        controller.flightPlans = List.of(new TestFlightPlan(
                "FP-US082-1",
                "LIS",
                "OPO",
                FlightPlanStatus.DRAFT,
                List.of()));
        controller.weatherData = List.of(weatherData(1L));

        InsertWeatherDataInFlightPlanUI ui = new InsertWeatherDataInFlightPlanUI(controller);

        ConsoleResult console = runUiWithInput(
                "FP-US082-1\nabc\n",
                ui::show);

        assertFalse(controller.insertCalled);
        assertTrue(console.output.contains("ERROR: Weather Data ID must be a number."));
    }

    @Test
    void us082InsertWeatherDataShouldPrintAccessDeniedWhenPilotDoesNotOwnFlightPlan() {
        CapturingInsertWeatherDataController controller =
                new CapturingInsertWeatherDataController(authService);
        controller.flightPlans = List.of(new TestFlightPlan(
                "FP-OTHER",
                "LIS",
                "OPO",
                FlightPlanStatus.DRAFT,
                List.of()));
        controller.weatherData = List.of(weatherData(1L));
        controller.errorToThrow = new SecurityException(
                "A pilot can only add weather data to their own flight plans.");

        InsertWeatherDataInFlightPlanUI ui = new InsertWeatherDataInFlightPlanUI(controller);

        ConsoleResult console = runUiWithInput(
                "FP-OTHER\n1\n",
                ui::show);

        assertEquals("FP-OTHER", controller.capturedFlightPlanId);
        assertEquals(1L, controller.capturedWeatherDataId);
        assertTrue(console.output.contains("ACCESS DENIED: A pilot can only add weather data"));
    }

    @Test
    void us082InsertWeatherDataShouldPrintControllerBusinessError() {
        CapturingInsertWeatherDataController controller =
                new CapturingInsertWeatherDataController(authService);
        controller.flightPlans = List.of(new TestFlightPlan(
                "FP-US082-1",
                "LIS",
                "OPO",
                FlightPlanStatus.DRAFT,
                List.of()));
        controller.weatherData = List.of(weatherData(1L));
        controller.errorToThrow = new IllegalStateException("Weather data not found: 999");

        InsertWeatherDataInFlightPlanUI ui = new InsertWeatherDataInFlightPlanUI(controller);

        ConsoleResult console = runUiWithInput(
                "FP-US082-1\n999\n",
                ui::show);

        assertEquals("FP-US082-1", controller.capturedFlightPlanId);
        assertEquals(999L, controller.capturedWeatherDataId);
        assertTrue(console.output.contains("ERROR: Weather data not found: 999"));
    }

    private ConsoleResult runUiWithInput(String input, Runnable uiAction) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thread writerThread = null;

        try {
            PipedInputStream inputStream = new PipedInputStream();
            PipedOutputStream inputWriter = new PipedOutputStream(inputStream);
            writerThread = scriptedConsoleWriter(input, inputWriter);

            System.setIn(inputStream);
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            writerThread.start();
            uiAction.run();
            writerThread.join(1000);
        } catch (IOException | InterruptedException e) {
            throw new AssertionError("Failed to run scripted console input.", e);
        }

        return new ConsoleResult(output.toString(StandardCharsets.UTF_8));
    }

    private static WeatherData weatherData(Long id) {
        AirControlArea area = new AirControlArea(
                AirControlAreaCode.of("LIS_AREA"),
                "Lisbon Area",
                500.0,
                new GeoBoundary(47.0, 36.0, -6.0, -20.0));

        return new TestWeatherData(
                id,
                area,
                TimePeriod.of(
                        LocalDateTime.of(2026, 5, 22, 10, 0),
                        LocalDateTime.of(2026, 5, 22, 11, 0)),
                Temperature.of(18.5),
                WindSpeed.of(12.0),
                WindDirection.of(270.0),
                Humidity.of(65.0),
                Pressure.of(1013.0));
    }

    private record ConsoleResult(String output) {
    }

    private Thread scriptedConsoleWriter(String input, PipedOutputStream inputWriter) {
        return new Thread(() -> {
            try (inputWriter) {
                for (String line : input.split("(?<=\\n)")) {
                    inputWriter.write(line.getBytes(StandardCharsets.UTF_8));
                    inputWriter.flush();
                    Thread.sleep(150);
                }
            } catch (IOException | InterruptedException e) {
                throw new AssertionError("Failed to write scripted console input.", e);
            }
        });
    }

    /**
     * Controller test double that captures the selected flight plan/weather
     * identifiers and returns configured data.
     */
    private static class CapturingInsertWeatherDataController extends InsertWeatherDataInFlightPlanController {
        private List<FlightPlan> flightPlans = List.of();
        private Iterable<WeatherData> weatherData = List.of();
        private FlightPlan updatedPlan;
        private RuntimeException errorToThrow;
        private boolean insertCalled;
        private String capturedFlightPlanId;
        private Long capturedWeatherDataId;

        CapturingInsertWeatherDataController(AuthService authService) {
            super(authService, new InMemoryFlightPlanRepository(), new InMemoryWeatherDataRepository());
        }

        @Override
        public List<FlightPlan> myFlightPlans() {
            return flightPlans;
        }

        @Override
        public Iterable<WeatherData> availableWeatherData() {
            return weatherData;
        }

        @Override
        public FlightPlan insertWeatherData(String flightPlanId, Long weatherDataId) {
            insertCalled = true;
            capturedFlightPlanId = flightPlanId;
            capturedWeatherDataId = weatherDataId;
            if (errorToThrow != null) {
                throw errorToThrow;
            }
            return updatedPlan;
        }
    }

    /**
     * Lightweight FlightPlan subclass used only to provide stable values to
     * the UI without building the full domain graph.
     */
    private static class TestFlightPlan extends FlightPlan {
        private final FlightPlanId id;
        private final String departureAirport;
        private final String arrivalAirport;
        private final FlightPlanStatus status;
        private final List<WeatherData> weatherData;

        TestFlightPlan(String id,
                       String departureAirport,
                       String arrivalAirport,
                       FlightPlanStatus status,
                       List<WeatherData> weatherData) {
            this.id = FlightPlanId.of(id);
            this.departureAirport = departureAirport;
            this.arrivalAirport = arrivalAirport;
            this.status = status;
            this.weatherData = weatherData;
        }

        @Override
        public FlightPlanId identity() {
            return id;
        }

        @Override
        public String departureAirport() {
            return departureAirport;
        }

        @Override
        public String arrivalAirport() {
            return arrivalAirport;
        }

        @Override
        public FlightPlanStatus status() {
            return status;
        }

        @Override
        public Pilot pilot() {
            return null;
        }

        @Override
        public List<WeatherData> weatherData() {
            return weatherData;
        }
    }

    /**
     * WeatherData subclass with a deterministic identifier for presentation
     * tests; production identifiers are normally assigned by JPA.
     */
    private static class TestWeatherData extends WeatherData {
        private final Long id;

        TestWeatherData(Long id,
                        AirControlArea area,
                        TimePeriod period,
                        Temperature temperature,
                        WindSpeed windSpeed,
                        WindDirection windDirection,
                        Humidity humidity,
                        Pressure pressure) {
            super(area, period, temperature, windSpeed, windDirection, humidity, pressure);
            this.id = id;
        }

        @Override
        public Long id() {
            return id;
        }

        @Override
        public Long identity() {
            return id;
        }
    }

    /**
     * Minimal user repository required by AuthService construction.
     */
    private static class InMemoryUserRepository implements UserRepository {
        private final Map<String, User> users = new HashMap<>();

        @Override
        public Optional<User> findByEmail(Email email) {
            return Optional.ofNullable(users.get(email.value()));
        }

        @Override
        public Optional<User> findActiveByEmail(Email email) {
            return findByEmail(email).filter(User::isActive);
        }

        @Override
        public Iterable<User> findActiveByRole(Role role) {
            return users.values().stream()
                    .filter(User::isActive)
                    .filter(user -> user.hasRole(role))
                    .toList();
        }

        @Override
        public boolean existsByEmail(Email email) {
            return users.containsKey(email.value());
        }

        @Override
        public <S extends User> S save(S entity) {
            users.put(entity.email().value(), entity);
            return entity;
        }

        @Override
        public Iterable<User> findAll() {
            return new ArrayList<>(users.values());
        }

        @Override
        public Optional<User> findById(Email id) {
            return findByEmail(id);
        }

        @Override
        public void delete(User entity) {
            users.remove(entity.email().value());
        }

        @Override
        public void deleteById(Email id) {
            users.remove(id.value());
        }

        @Override
        public long count() {
            return users.size();
        }

        @SuppressWarnings("unused")
        void addUser(String email, Role role) {
            save(new User(
                    new Email(email),
                    "Password123",
                    UserName.of("Test User"),
                    PhoneNumber.of("123456789"),
                    Set.of(role)));
        }
    }
}

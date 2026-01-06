package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.Range;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

@TeleOp(name = "TurretAutoAim", group = "Test")
public class TurretAutoAim extends LinearOpMode {

    // --- НАСТРОЙКИ (КОНСТАНТЫ) ---
    // Лимиты энкодера (подбери опытным путем аккуратно!)
    final int TURRET_MAX_TICKS = 1500;  // Например, 90 градусов влево
    final int TURRET_MIN_TICKS = -1500; // Например, 90 градусов вправо

    // PID коэффициенты (нужен тюнинг)
    final double kP = 0.003; // Пропорциональный коэффициент: Мощность на 1 пиксель ошибки
    final double FF = 0.0;   // FeedForward (если башня тяжелая, чтобы преодолеть трение)

    // Тестовый режим
    boolean TEST_MODE = true;
    final double TEST_SPEED_LIMIT = 0.3; // 30% мощности в тестовом режиме

    // --- ОБОРУДОВАНИЕ ---
    DcMotorEx turretMotor;
    VisionPortal visionPortal;
    AprilTagProcessor aprilTag;

    @Override
    public void runOpMode() {
        // 1. Инициализация железа
        turretMotor = hardwareMap.get(DcMotorEx.class, "turret"); // Имя в конфиге

        // Важно: сброс энкодера при старте.
        // ВНИМАНИЕ: Перед нажатием INIT выставь башню ровно по центру!
        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        turretMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // 2. Инициализация камеры (VisionPortal - новый стандарт SDK)
        aprilTag = AprilTagProcessor.easyCreateWithDefaults();
        visionPortal = VisionPortal.easyCreateWithDefaults(
                hardwareMap.get(WebcamName.class, "Webcam 1"), aprilTag);

        telemetry.addLine("Ready. Manually center turret before Start!");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {
            // Переключение тестового режима на лету (геймпад 1 кнопка A)
            if (gamepad1.a) {
                TEST_MODE = !TEST_MODE;
                sleep(200); // анти-дребезг
            }

            // --- ЛОГИКА ЗРЕНИЯ ---
            List<AprilTagDetection> currentDetections = aprilTag.getDetections();
            double motorPower = 0;
            boolean targetFound = false;
            double targetX = 0;

            // Ищем нужный тег (или любой тег)
            for (AprilTagDetection detection : currentDetections) {
                if (detection.metadata != null) {
                    // Здесь можно добавить фильтр по ID тега, если нужно
                    targetX = detection.center.x;
                    targetFound = true;
                    break; // Берем первый попавшийся или конкретный
                }
            }

            // --- РАСЧЕТ УПРАВЛЕНИЯ ---

            if (targetFound) {
                // Сценарий 1: Тег виден -> PID регулирование
                // Центр изображения камеры (обычно 640x480, значит центр 320)
                double frameCenter = 320.0;
                double error = targetX - frameCenter; // Ошибка в пикселях

                // P-регулятор: чем больше ошибка, тем быстрее крутим
                // Если error положительная (тег справа), крутим вправо (мощность +)
                // Проверь полярность мотора! Возможно придется поставить минус перед kP
                motorPower = error * kP;

                // Добавляем FeedForward (минимальная тяга) если нужно
                if (Math.abs(error) > 5) { // Мертвая зона в 5 пикселей
                    motorPower += Math.signum(error) * FF;
                } else {
                    motorPower = 0; // Мы в центре
                }

            } else {
                // Сценарий 2: Тег НЕ виден -> Локализация или Возврат

                // ВАРИАНТ А: Просто вернуть в ноль (безопасно)
                int currentPos = turretMotor.getCurrentPosition();
                if (Math.abs(currentPos) > 20) { // Мертвая зона 20 тиков
                    // Простейший P-регулятор для возврата в ноль
                    motorPower = (0 - currentPos) * 0.002;
                } else {
                    motorPower = 0;
                }

                /* ВАРИАНТ Б (СЛОЖНЫЙ): Использовать локализацию
                   Если у тебя есть координаты робота (x, y, heading) из RoadRunner:
                   double targetAngle = Math.atan2(tagY - robotY, tagX - robotX) - robotHeading;
                   // Превратить угол в тики мотора и отправить туда башню.
                   // Это требует настроенного RoadRunner или Odometry.
                */
            }

            // --- БЕЗОПАСНОСТЬ (LIMITS & NORMALIZATION) ---
            int currentPos = turretMotor.getCurrentPosition();

            // 1. Тестовый режим (Limit Speed)
            if (TEST_MODE) {
                motorPower = Range.clip(motorPower, -TEST_SPEED_LIMIT, TEST_SPEED_LIMIT);
            } else {
                motorPower = Range.clip(motorPower, -1.0, 1.0);
            }

            // 2. Программные лимиты (Soft Stops) - чтобы не порвать провода
            // Если мы уперлись в MAX и хотим ехать дальше в плюс -> запретить
            if (currentPos > TURRET_MAX_TICKS && motorPower > 0) {
                motorPower = 0;
            }
            // Если мы уперлись в MIN и хотим ехать дальше в минус -> запретить
            if (currentPos < TURRET_MIN_TICKS && motorPower < 0) {
                motorPower = 0;
            }

            // --- ПРИМЕНЕНИЕ ---
            turretMotor.setPower(motorPower);

            // --- ТЕЛЕМЕТРИЯ ---
            telemetry.addData("Mode", TEST_MODE ? "TEST (Slow)" : "COMBAT (Full)");
            telemetry.addData("Target Found", targetFound);
            telemetry.addData("Pos", currentPos);
            telemetry.addData("Power", motorPower);
            telemetry.update();
        }
    }
}
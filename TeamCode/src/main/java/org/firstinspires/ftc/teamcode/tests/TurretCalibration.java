package org.firstinspires.ftc.teamcode.tests;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

@TeleOp(name = "Turret Calibration (Setup)", group = "Test")
public class TurretCalibration extends LinearOpMode {

    DcMotorEx turretMotor;

    @Override
    public void runOpMode() {
        // Инициализация
        turretMotor = hardwareMap.get(DcMotorEx.class, "turret"); // Убедись, что имя совпадает с конфигом

        // СБРОС: Считаем текущее положение нулем при запуске
        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);

        // ВАЖНО: Используем RUN_WITHOUT_ENCODER для прямого управления мощностью
        turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        // ВАЖНО: FLOAT позволяет крутить мотор руками (если редуктор позволяет)
        // Если башня падает под своим весом, поменяй на BRAKE, но тогда крути только джойстиком
        turretMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        telemetry.addLine("Готов к калибровке.");
        telemetry.addLine("1. Выставь башню в ЦЕНТР (прямо) руками.");
        telemetry.addLine("2. Нажми Start.");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {

            // --- УПРАВЛЕНИЕ ---
            // Левый стик геймпада 1.
            // Множитель 0.2 нужен для ОЧЕНЬ медленного движения (чтобы не порвать провода)
            double power = -gamepad1.left_stick_y * 0.2;
            turretMotor.setPower(power);

            // Кнопка X для сброса нуля "на лету", если выставил криво
            if (gamepad1.x) {
                turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            }

            // --- ВЫВОД ДАННЫХ ---
            int currentPos = turretMotor.getCurrentPosition();

            telemetry.addData("--- ТЕКУЩАЯ ПОЗИЦИЯ ---", currentPos);
            telemetry.addLine("\nИНСТРУКЦИЯ:");
            telemetry.addLine("1. Аккуратно поверни башню ВЛЕВО до предела проводов.");
            telemetry.addLine("   Запиши число (это MAX_TICKS).");
            telemetry.addLine("2. Поверни ВПРАВО до предела.");
            telemetry.addLine("   Запиши число (это MIN_TICKS).");
            telemetry.addLine("\nКнопка X - Сбросить ноль здесь");

            telemetry.update();
        }
    }
}
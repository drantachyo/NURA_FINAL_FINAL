package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Intake {
    private DcMotorEx intakeMotor;

    // Настройки мощности
    private final double INTAKE_POWER = 1.0;  // Засасывание / Подача
    private final double OUTTAKE_POWER = -1.0; // Выплевывание

    public enum IntakeState {
        IN,
        OUT,
        OFF
    }
    private IntakeState currentState = IntakeState.OFF;

    public Intake(HardwareMap hwMap) {
        // Замените "Intake" на имя из вашего конфига
        intakeMotor = hwMap.get(DcMotorEx.class, "Intake");

        intakeMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
    }

    public void update() {
        // Логика просто устанавливает мощность в зависимости от состояния
        switch (currentState) {
            case IN:
                intakeMotor.setPower(INTAKE_POWER);
                break;
            case OUT:
                intakeMotor.setPower(OUTTAKE_POWER);
                break;
            case OFF:
                intakeMotor.setPower(0);
                break;
        }
    }

    // === КОМАНДЫ ===
    // Используется классом Shooter для подачи
    public void intake() {
        currentState = IntakeState.IN;
    }

    public void outtake() {
        currentState = IntakeState.OUT;
    }

    public void stop() {
        currentState = IntakeState.OFF;
    }

    public IntakeState getState() {
        return currentState;
    }
}
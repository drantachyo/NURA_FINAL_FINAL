package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

public class Shooter {
    private DcMotorEx flywheelMotor;
    private Servo gateServo;
    private Intake intake; // Добавляем подсистему Intake

    private static final double TICKS_PER_REV = 28.0;

    // === RPM & PIDF НАСТРОЙКИ (НУЖНО ТЮНИТЬ!) ===
    private double currentTargetRPM = 3000;
    public static double RPM_TOLERANCE = 100; // TrashHold переименован для ясности
    public static double PID_F = 11.5;
    public static double PID_P = 1.5;

    // === СЕРВО & ТАЙМИНГ (НУЖНО ТЮНИТЬ!) ===
    public static double GATE_OPEN_POS = 0.4;
    public static double GATE_CLOSED_POS = 0.8;

    // Временные интервалы для процесса стрельбы (все в мс)
    private static final long GATE_OPEN_DELAY_MS = 200; // Время на открытие серво
    private static final long FEED_DURATION_MS = 1000;  // Время работы интейка для подачи (ваши 1.20 сек - 200мс)
    private static final long TOTAL_PROCESS_TIME_MS = GATE_OPEN_DELAY_MS + FEED_DURATION_MS;
    private static final long COOL_DOWN_DELAY_MS = 100; // Пауза для закрытия серво

    // === СОСТОЯНИЯ ===
    public enum ShootState {
        IDLE,           // Готов к стрельбе / Ожидание команды
        OPENING_GATE,   // Открываем серво (ждем 200 мс)
        FEEDING,        // Интейк включен (подача)
        CLOSING_GATE    // Закрываем серво
    }
    private ShootState currentShootState = ShootState.IDLE;

    private boolean isSpinning = false;
    private ElapsedTime feedTimer = new ElapsedTime(); // Таймер процесса

    public Shooter(HardwareMap hwMap) {
        flywheelMotor = hwMap.get(DcMotorEx.class, "Shooter");
        flywheelMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        flywheelMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        flywheelMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        // Установка PIDF коэффициентов
        com.qualcomm.robotcore.hardware.PIDFCoefficients pidf =
                flywheelMotor.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);
        pidf.p = PID_P;
        pidf.f = PID_F;
        flywheelMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidf);

        gateServo = hwMap.get(Servo.class, "GateServo");
        gateServo.setPosition(GATE_CLOSED_POS);

        // Инициализация подсистемы Intake
        intake = new Intake(hwMap);
    }

    public void update() {
        // --- 1. Логика мотора маховика ---
        if (isSpinning) {
            double velocityTicks = (currentTargetRPM * TICKS_PER_REV) / 60.0;
            flywheelMotor.setVelocity(velocityTicks);
        } else {
            flywheelMotor.setVelocity(0);
        }

        // --- 2. Машина состояний стрельбы ---
        switch (currentShootState) {
            case IDLE:
                // Интейк должен быть остановлен.
                intake.stop();
                break;

            case OPENING_GATE:
                // Ждем, пока серво откроется (200 мс)
                if (feedTimer.milliseconds() >= GATE_OPEN_DELAY_MS) {
                    currentShootState = ShootState.FEEDING;
                    // Серво открыто, начинаем подачу
                    intake.intake();
                }
                break;

            case FEEDING:
                // Интейк работает (1000 мс)
                if (feedTimer.milliseconds() >= TOTAL_PROCESS_TIME_MS) {
                    // Время подачи истекло
                    currentShootState = ShootState.CLOSING_GATE;
                    intake.stop(); // Останавливаем интейк
                    gateServo.setPosition(GATE_CLOSED_POS); // Закрываем заслонку
                }
                break;

            case CLOSING_GATE:
                // Пауза, чтобы убедиться, что серво закрылось, прежде чем снова стрелять
                if (feedTimer.milliseconds() >= TOTAL_PROCESS_TIME_MS + COOL_DOWN_DELAY_MS) {
                    currentShootState = ShootState.IDLE;
                }
                break;
        }

        // ВАЖНО: Обновление интейка (если в его классе есть логика)
        intake.update();
    }

    // === КОМАНДЫ ===
    public void shoot() {
        // Только если маховик готов, и мы сейчас не в процессе стрельбы
        if (isReadyToShoot() && currentShootState == ShootState.IDLE) {
            currentShootState = ShootState.OPENING_GATE;
            gateServo.setPosition(GATE_OPEN_POS);
            feedTimer.reset();
        }
    }

    public void startFlywheel() { isSpinning = true; }
    public void stopFlywheel() { isSpinning = false; }
    public void setTargetRPM(double rpm) { this.currentTargetRPM = rpm; }

    // === ТЕЛЕМЕТРИЯ ===
    public double getCurrentRPM() {
        return (flywheelMotor.getVelocity() * 60.0) / TICKS_PER_REV;
    }
    public double getTargetRPM() {
        return currentTargetRPM;
    }
    public boolean isReadyToShoot() {
        return isSpinning && Math.abs(getCurrentRPM() - currentTargetRPM) < RPM_TOLERANCE;
    }
    public ShootState getShootState() {
        return currentShootState;
    }
}
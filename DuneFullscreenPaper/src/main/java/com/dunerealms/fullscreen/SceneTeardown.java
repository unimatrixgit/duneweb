package com.dunerealms.fullscreen;

import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class SceneTeardown {
    private SceneTeardown() {}

    record Position(UUID world, double x, double y, double z) {}

    static boolean restore(Position saved, BooleanSupplier teleport, Supplier<Position> current) {
        return teleport.getAsBoolean() && saved.equals(current.get());
    }

    static void run(BooleanSupplier restore, Runnable select, Runnable dismiss, Runnable rejected,
                    Consumer<Throwable> report, Runnable... cleanup) {
        boolean clean = true;
        for (Runnable step : cleanup) {
            try {
                step.run();
            } catch (RuntimeException | LinkageError failure) {
                clean = false;
                report.accept(failure);
            }
        }

        boolean restored = false;
        try {
            restored = restore.getAsBoolean();
        } catch (RuntimeException | LinkageError failure) {
            report.accept(failure);
        }

        if (select != null && restored && clean) {
            try {
                select.run();
            } catch (RuntimeException | LinkageError failure) {
                dismiss.run();
                report.accept(failure);
            }
        } else {
            dismiss.run();
            if (select != null || !restored) rejected.run();
        }
    }
}

package model;

/**
 * Test helper: a thread that runs a task and keeps the exception it threw (if any),
 * so the test can verify afterward that no thread failed.
 */
class ConcurrentWorker extends Thread {

    interface Task {
        void run() throws Exception;
    }

    private final Task task;
    private volatile Throwable error;

    ConcurrentWorker(Task task) {
        this.task = task;
    }

    @Override
    public void run() {
        try {
            task.run();
        } catch (Throwable t) {
            error = t;
        }
    }

    Throwable getError() {
        return error;
    }
}

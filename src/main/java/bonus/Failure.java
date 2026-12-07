package bonus;

final class Failure extends RuntimeException {
    final int status;

    Failure(int status, String code) {
        super(code);
        this.status = status;
    }
}

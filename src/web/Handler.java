package web;

@FunctionalInterface
public interface Handler {
    void handle(Ctx ctx) throws Exception;
}

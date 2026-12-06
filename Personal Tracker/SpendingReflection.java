public enum SpendingReflection {
    NECESSARY("Necessary"),
    OPTIONAL("Optional"),
    IMPULSE("Impulse");

    private final String label;

    SpendingReflection(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}

package littlejlib.javabuildhelper.check;

/** One result of a check: how bad, what was found and what to do, and the guide topic that explains it. */
public record Finding(Level level, String what, String topic) {

    static Finding rule(String what, String topic) { return new Finding(Level.RULE, what, topic); }

    static Finding warn(String what, String topic) { return new Finding(Level.WARN, what, topic); }

    static Finding info(String what, String topic) { return new Finding(Level.INFO, what, topic); }
}

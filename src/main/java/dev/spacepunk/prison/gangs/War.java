package dev.spacepunk.prison.gangs;

/** One gang war, saved in gangs-data.json. Field names are JSON keys; keep them stable. */
final class War {
    enum State { BOOKED, LIVE, OVER }

    String id;
    String attacker;
    String defender;
    /** Names/tags kept so finished wars still read well after a disband. */
    String attackerName, attackerTag, defenderName, defenderTag;
    long stake;
    boolean accepted;
    long declaredAt;
    long startsAt;
    long endsAt;
    State state = State.BOOKED;
    long attackerScore, defenderScore;
    long attackerKills, defenderKills;
    /** Gang id of the winner once over; null for a draw. */
    String winner;
    /** Why it ended early ("surrender", "disband"), or null. */
    String endedBy;
    boolean warned;

    boolean involves(String gangId) { return gangId != null && (gangId.equals(attacker) || gangId.equals(defender)); }

    String enemyOf(String gangId) { return gangId.equals(attacker) ? defender : attacker; }

    boolean active() { return state != State.OVER; }
}

package com.shumtugle.skydysh;

/**
 * Jose's problems, white to move and mate: found by the game's own player at games with itself (see
 * ChessMaker on the desktop stand), cleared of what has no part in them, each with one first move
 * only that does it. The moves it takes, then the position.
 */
final class ChessProblems {
    private static final String[] ALL = {
        "1 8/8/3r4/1P1k4/5Q2/8/7K/4R3 w - -",
        "1 8/8/4B3/1r6/8/1P1k1P2/1Q3K2/8 w - -",
        "1 6k1/5p2/1p3B2/8/8/5K2/8/1Q5R w - -",
        "1 1Q4R1/3k3r/2b5/5P2/8/8/8/5K2 w - -",
        "1 8/r2BQ3/kp6/p7/2P5/8/8/4K3 w - -",
        "1 8/R7/2kbB3/2pN4/2P5/8/8/4K3 w - -",
        "1 1Q6/r7/kpB5/p7/2P5/8/8/6K1 w - -",
        "1 8/1r6/1nkb4/3N4/2P5/8/1Q6/5K2 w - -",
        "2 2k5/8/8/1R1B4/R1p5/8/8/3K4 w - -",
        "1 3qk3/3n4/4P3/1B6/8/5Q2/6R1/5K2 w - -",
        "2 1R2b1k1/8/8/5p2/3Q4/8/4K3/8 w - -",
        "1 8/8/1p5Q/k1N5/P7/BP6/5K2/3r4 w - -",
        "2 6k1/6n1/6Qp/1p6/3N4/8/8/4K3 w - -",
        "1 5R2/8/6B1/1p6/6k1/4PN2/2R2P1K/8 w - -",
        "2 2b2Q2/7k/8/4p3/6P1/4B3/8/4K3 w - -",
        "1 5n2/5B2/8/3R4/5pkp/8/2K3P1/7N w - -",
        "2 k7/2Q4p/rp1P4/8/p7/8/3K4/8 w - -",
        "1 4r3/8/8/7R/3Bnk2/5B2/5P2/5KN1 w - -",
        "2 8/7k/1p6/p1p2PQ1/8/8/7K/2n5 w - -",
        "1 2bkr3/3q4/3B4/2Q5/8/4p3/3R4/4K3 w - -",
        "2 3B1k2/5r2/2R3Q1/8/4N3/P7/K7/8 w - -",
        "1 5b2/4qk2/4p3/8/2B1QN2/8/8/4K2R w - -",
        "2 4k3/1Q6/3r1R1p/8/6P1/3P4/6K1/8 w - -",
        "1 8/8/p1Q5/5R2/1k6/3P4/1qPK4/1N6 w - -",
        "2 Q7/6r1/4k3/3Np1p1/2B1P3/8/1K6/8 w - -",
        "1 8/2p5/3kp3/1B1p4/3Q1P2/8/8/2R3K1 w - -",
        "2 8/7N/3k1P2/R6p/2Q5/2p5/3b4/K7 w - -",
        "1 8/1rp5/Qpkp4/8/1PP5/8/8/7K w - -",
        "2 1Q3n2/8/k7/1p6/rP1NP1K1/8/8/8 w - -",
        "1 8/4bppB/4pk2/8/5PP1/8/8/2B1K2R w - -",
        "2 4b3/6Q1/k7/1p1N4/P2p4/5P2/8/3K4 w - -",
        "1 8/2ppq3/3kp3/8/3NP3/3N4/6B1/R1B1K3 w - -",
        "2 2kr4/2p5/2Q5/p7/R4p2/3P4/8/5K2 w - -",
        "3 8/1k6/1b6/1R5p/8/2Q5/K7/8 w - -",
        "2 1R6/3k4/1R6/4pN2/4p3/B3P3/2K5/8 w - -",
        "3 k7/4R1P1/8/2p5/5B1K/8/6r1/8 w - -",
        "2 Q7/p2b2p1/4k3/4p3/4P3/8/8/2K2B2 w - -",
        "3 8/7k/6n1/5BPp/8/Q7/8/3K4 w - -",
        "2 4Q3/8/3k4/4pR2/2PN3p/8/6B1/5K2 w - -",
        "3 3k4/3b4/3Q4/8/2R5/4P3/1b3K2/8 w - -",
        "2 1R6/7k/4p3/3pQ3/4n1p1/3Q4/8/6K1 w - -",
        "3 6k1/6n1/6Qp/8/3N4/2N5/1p6/4K3 w - -",
        "2 R3Q3/8/r1p5/k7/P7/8/1P5R/4K3 w - -",
        "3 8/3QN3/p4k2/7p/4P3/8/6B1/4K3 w - -",
        "2 B7/2Q3n1/7p/8/1p1kP3/4R3/1K6/8 w - -",
        "3 7Q/5k2/2p5/1n3P2/6K1/2P1N3/8/8 w - -",
        "2 7k/5p2/3P1P2/6p1/4Q3/8/6pr/4K1R1 w - -",
        "3 6k1/2Q3b1/3B4/7p/3R1P2/8/7K/8 w - -",
        "2 2b1Q3/7k/4pp2/4p2p/5P2/8/8/3K1R2 w - -",
        "3 RQ6/5kp1/3n1p2/8/5P2/8/8/6K1 w - -",
        "2 Qn1k4/8/8/2P1p3/8/5r2/4R3/1R2Kn2 w - -",
        "3 3k4/1Q6/4q3/2R5/4p3/6N1/5PK1/8 w - -",
        "2 3Q1Q2/kq6/1p6/6R1/8/P2B4/8/1K4n1 w - -",
        "3 3k4/1Q6/4q3/8/4p3/2R3N1/5PK1/8 w - -",
        "2 5k2/5q2/5R2/1p6/p4P2/2p1R3/5KQ1/8 w - -",
        "3 5kbR/8/5B2/pB5p/8/1p2K3/8/8 w - -",
        "2 8/1R3Rpr/4k3/p6p/5P2/B1P5/8/5K2 w - -",
        "3 8/1N2k3/8/P7/3P3P/1Q5p/8/1R5K w - -",
        "2 8/3R4/1k5r/1p6/p3Q3/R1P1N3/1P6/3K4 w - -",
        "3 rn6/8/8/3pQ3/P5k1/R1P5/8/2K5 w - -",
        "2 8/p1P1krRN/1p6/7p/5P2/3Q4/8/5K2 w - -",
        "3 4N1Q1/3k4/3p1P2/B7/7p/5p2/5KP1/8 w - -",
        "2 4kr2/4p3/3pQ3/r4B2/P4P2/8/5K2/6R1 w - -",
        "3 r7/8/8/p2p3Q/3P1k2/R1P5/7P/2K5 w - -",
        "2 q3k3/5p2/3Qp3/3p4/3P4/p3N3/5K2/R7 w - -",
        "3 3rk2r/1P6/2RBB3/4p2p/8/8/4K3/6R1 w - -",
        "2 2b4R/4k1P1/1pp1p3/4P3/8/3p4/2PB2K1/8 w - -",
        "3 R7/7p/7k/3Pp1r1/3n2P1/7P/3B4/3K3R w - -",
        "2 1R6/rb6/4N3/1kP1N3/3P4/1P6/6B1/2B3K1 w - -",
        "3 Q4b2/3rk1q1/2B3p1/4P1N1/5P1Q/8/4K3/R7 w - -",
        "2 2q1kbR1/2rr1p2/2B5/1p2P3/1P6/2Q5/8/5K2 w - -",
        "3 1R6/4n1b1/2k5/1RP1pp2/4P3/3PB3/8/3BK3 w - -"
    };
    static final int COUNT = ALL.length;

    private ChessProblems() {
    }

    /** The k-th, round again from the first past the last. */
    static String at(int k) {
        return ALL[k % COUNT].substring(2);
    }

    static int moves(int k) {
        return ALL[k % COUNT].charAt(0) - '0';
    }
}

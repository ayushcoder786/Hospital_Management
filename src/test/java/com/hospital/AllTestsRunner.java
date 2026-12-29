package com.hospital;

/**
 * Runs all unified Hospital Appointment Management System tests covering CO1, CO2, and CO3.
 */
public class AllTestsRunner {

    public static void main(String[] args) {
        System.out.println("=== Running Unified Hospital Appointment Management Test Suite ===\n");

        TestAssert co1 = DomainModelTest.runAll();
        TestAssert co2 = BehaviouralContractAndLspTest.runAll();
        TestAssert co3 = SolidAndPatternsTest.runAll();

        int totalPassed = co1.getPassed() + co2.getPassed() + co3.getPassed();
        int totalFailed = co1.getFailed() + co2.getFailed() + co3.getFailed();

        System.out.println("\n=== Summary ===");
        System.out.println("DomainModelTest (CO1)              : " + co1.getPassed() + " passed, " + co1.getFailed() + " failed");
        System.out.println("BehaviouralContractAndLspTest (CO2): " + co2.getPassed() + " passed, " + co2.getFailed() + " failed");
        System.out.println("SolidAndPatternsTest (CO3)         : " + co3.getPassed() + " passed, " + co3.getFailed() + " failed");
        System.out.println("TOTAL                              : " + totalPassed + " passed, " + totalFailed + " failed");

        if (totalFailed > 0) {
            System.exit(1);
        }
    }
}

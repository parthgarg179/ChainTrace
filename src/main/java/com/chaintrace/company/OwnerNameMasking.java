package com.chaintrace.company;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * How much of the owners' names a company lets ChainTrace show. Set per company with
 * the optional YAML key {@code ownerNameMasking}; when the key is missing it is NONE.
 *
 * Masking keeps each word's first letter and hides the rest ("Priya Sharma" becomes
 * "P**** S*****"), so a buyer can still compare initials with the seller's ID. It is
 * applied on the way out (JSON and CSV) and never changes the company's data, which
 * ChainTrace does not store anyway.
 *
 * Like {@link PasswordEncoding}, each constant carries its own rule (an enum with
 * constant-specific behaviour), and there is no Spring dependency, so it is unit-testable.
 */
public enum OwnerNameMasking {

    /** Every name in full (the original behaviour). */
    NONE {
        @Override
        boolean hides(boolean currentOwner) {
            return false;
        }
    },

    /** The current owner in full; previous owners masked. */
    CURRENT_OWNER_ONLY {
        @Override
        boolean hides(boolean currentOwner) {
            return !currentOwner;
        }
    },

    /** Every name masked, the current owner's included. */
    FULL_MASK {
        @Override
        boolean hides(boolean currentOwner) {
            return true;
        }
    };

    /** @return true if this rule hides the name of an owner with this current/previous status. */
    abstract boolean hides(boolean currentOwner);

    /** @return the name to show for one owner under this rule. */
    public String apply(String fullName, boolean currentOwner) {
        return hides(currentOwner) ? mask(fullName) : fullName;
    }

    /**
     * Masks every word of a name: "Priya Sharma" becomes "P**** S*****".
     * Null and blank names are returned unchanged, because there is nothing to hide.
     */
    public static String mask(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return fullName;
        }
        return Arrays.stream(fullName.trim().split("\\s+"))
                .map(word -> word.charAt(0) + "*".repeat(word.length() - 1))
                .collect(Collectors.joining(" "));
    }
}

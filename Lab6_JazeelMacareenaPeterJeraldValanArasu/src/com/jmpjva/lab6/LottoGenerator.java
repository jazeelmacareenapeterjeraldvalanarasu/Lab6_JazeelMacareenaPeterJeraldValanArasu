package com.jmpjva.lab6;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author jazeel
 * @since 2026-12-13
 * What this code does:
 * Generates unique random lotto numbers using SecureRandom.
 * The numbers are inside the min-max range, have no duplicates in one draw, and are returned in ascending order.
 */

public class LottoGenerator {

    // SecureRandom is used instead of java.util.Random or Math.random()
    private final SecureRandom secureRandom = new SecureRandom();

    public List<Integer> generate(int min, int max, int quantity) {
        List<Integer> numbers = new ArrayList<>();

        while (numbers.size() < quantity) {
            // nextInt(bound) gives 0 to bound-1, so this gives min to max (inclusive)
            int number = min + secureRandom.nextInt(max - min + 1);

            // only add the number if it is not already in this draw
            if (!numbers.contains(number)) {
                numbers.add(number);
            }
        }

        // show the numbers in ascending order
        Collections.sort(numbers);
        return numbers;
    }

    // turns [3, 12, 40] into "3, 12, 40"
    public static String format(List<Integer> numbers) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < numbers.size(); i++) {
            sb.append(numbers.get(i));
            if (i < numbers.size() - 1) {
                sb.append(", ");
            }
        }
        return sb.toString();
    }
}

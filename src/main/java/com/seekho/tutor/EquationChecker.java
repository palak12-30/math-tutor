package com.seekho.tutor;

import java.math.BigInteger;

public class EquationChecker {

    // Represents a linear expression: coefficient * x + constant.
    private record Linear(BigInteger coefficient, BigInteger constant) {

        Linear add(Linear other) {
            return new Linear(
                    coefficient.add(other.coefficient),
                    constant.add(other.constant)
            );
        }

        Linear negate() {
            return new Linear(coefficient.negate(), constant.negate());
        }

        Linear multiply(Linear other) {
            if (coefficient.signum() != 0 && other.coefficient.signum() != 0) {
                throw new IllegalArgumentException("Only linear equations are supported.");
            }

            return new Linear(
                    coefficient.multiply(other.constant)
                            .add(other.coefficient.multiply(constant)),
                    constant.multiply(other.constant)
            );
        }
    }

    public static boolean sameSolutions(String first, String second) {
        Linear a = parseEquation(first);
        Linear b = parseEquation(second);

        // With no x term, the equation is either always true or always false.
        if (a.coefficient().signum() == 0 || b.coefficient().signum() == 0) {
            return a.coefficient().signum() == 0
                    && b.coefficient().signum() == 0
                    && (a.constant().signum() == 0) == (b.constant().signum() == 0);
        }

        // Compare the two solutions exactly by cross-multiplying.
        return a.constant().multiply(b.coefficient())
                .equals(b.constant().multiply(a.coefficient()));
    }

    private static Linear parseEquation(String equation) {
        if (equation == null || equation.length() > 200) {
            throw new IllegalArgumentException("Enter an equation of up to 200 characters.");
        }

        String[] sides = equation.replace('−', '-').replace('×', '*').split("=", -1);
        if (sides.length != 2) {
            throw new IllegalArgumentException("Each line needs one equals sign.");
        }

        Linear left = new Parser(sides[0]).parse();
        Linear right = new Parser(sides[1]).parse();
        return left.add(right.negate());
    }

    private static class Parser {
        private final String text;
        private int position;

        Parser(String text) {
            this.text = text;
        }

        Linear parse() {
            Linear result = sum();
            if (peek() != '\0') {
                throw new IllegalArgumentException("Unexpected symbol at position " + (position + 1));
            }
            return result;
        }

        private Linear sum() {
            Linear result = product();
            while (true) {
                if (take('+')) {
                    result = result.add(product());
                } else if (take('-')) {
                    result = result.add(product().negate());
                } else {
                    return result;
                }
            }
        }

        private Linear product() {
            Linear result = factor();
            while (true) {
                if (take('*')) {
                    result = result.multiply(factor());
                } else if (peek() == '(' || peek() == 'x') {
                    // Supports implicit multiplication in 3x and 3(x + 2).
                    result = result.multiply(factor());
                } else {
                    return result;
                }
            }
        }

        private Linear factor() {
            if (take('-')) return factor().negate();
            if (take('+')) return factor();
            if (take('x')) return new Linear(BigInteger.ONE, BigInteger.ZERO);

            if (take('(')) {
                Linear value = sum();
                if (!take(')')) throw new IllegalArgumentException("Missing closing bracket.");
                return value;
            }

            peek(); // Skip spaces before the number.
            int start = position;
            while (position < text.length() && Character.isDigit(text.charAt(position))) {
                position++;
            }
            if (position == start) {
                throw new IllegalArgumentException("Expected a number, x, or a bracket.");
            }
            return new Linear(BigInteger.ZERO, new BigInteger(text.substring(start, position)));
        }

        private char peek() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
            return position < text.length() ? text.charAt(position) : '\0';
        }

        private boolean take(char expected) {
            if (peek() != expected) return false;
            position++;
            return true;
        }
    }
}
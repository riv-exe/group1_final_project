package com.example.group1_final_project.utils;

import androidx.annotation.NonNull;

import java.util.Objects;
public abstract class ValidationResult {

    private ValidationResult() {
    }
    public static final class Success extends ValidationResult {
        public static final Success INSTANCE = new Success();

        private Success() {
        }

        @NonNull
        @Override
        public String toString() {
            return "Success";
        }
    }
    public static final class Error extends ValidationResult {
        private final String message;

        public Error(@NonNull String message) {
            this.message = message;
        }

        @NonNull
        public String getMessage() {
            return message;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            return Objects.equals(message, ((Error) o).message);
        }

        @Override
        public int hashCode() {
            return Objects.hash(message);
        }

        @NonNull
        @Override
        public String toString() {
            return "Error(message=" + message + ")";
        }
    }
}
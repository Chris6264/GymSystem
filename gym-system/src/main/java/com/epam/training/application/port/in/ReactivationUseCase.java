package com.epam.training.application.port.in;

public interface ReactivationUseCase {
    void reactivate(String username, String password);
}
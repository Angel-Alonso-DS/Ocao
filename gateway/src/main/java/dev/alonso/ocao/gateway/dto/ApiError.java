package dev.alonso.ocao.gateway.dto;

public record ApiError(ErrorDetail error) {
    public record ErrorDetail(String message, String type, String code) {}
}
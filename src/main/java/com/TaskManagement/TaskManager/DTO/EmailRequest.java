package com.TaskManagement.TaskManager.DTO;

//Java records automatically provide a constructor, accessor methods, equals(), hashCode() and toString().
public record EmailRequest(
        String to,
        String subject,
        String body
) {
}
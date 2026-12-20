package com.TaskManagement.TaskManager.DTO;

import java.util.List;

public record CursorPageResponse<T>(
        List<T> items,
        String nextCursor
) {
}
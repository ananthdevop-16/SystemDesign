package com.TaskManagement.TaskManager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class TaskManagerApplicationTests {

    @Test
    void mainMethodTest() {

        try (var mocked = mockStatic(SpringApplication.class)) {

            TaskManagerApplication.main(new String[]{});

            mocked.verify(() ->
                    SpringApplication.run(TaskManagerApplication.class, new String[]{})
            );
        }
    }
}
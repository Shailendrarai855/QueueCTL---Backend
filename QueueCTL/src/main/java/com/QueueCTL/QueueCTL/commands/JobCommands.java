package com.QueueCTL.QueueCTL.commands;

import com.QueueCTL.QueueCTL.services.CommandService;
import com.QueueCTL.QueueCTL.services.WorkerService;
import lombok.RequiredArgsConstructor;
import org.springframework.shell.command.annotation.Command;
import org.springframework.shell.standard.ShellComponent;
import org.springframework.shell.standard.ShellMethod;
import org.springframework.shell.standard.ShellOption;

@ShellComponent
@RequiredArgsConstructor
public class JobCommands {

    private final CommandService commandService;
    private final WorkerService workerService;


    @ShellMethod(key = "queuectl enqueue ", value = "Add a new job to the queue")
    public String enqueue(@ShellOption(help = "Job JSON data") String jobJson) {
        return commandService.enqueueJob(jobJson);
    }

    @ShellMethod(key = {"queuectl worker start"}, value = "Start one or more worker threads")
    public String startWorkers(@ShellOption(defaultValue = "1") int count) {
        return workerService.startWorkers(count);
    }

    @ShellMethod(
            key = {"queuectl worker stop"},
            value = "Stop all workers gracefully"
    )
    public String stopWorkers() {
        return workerService.stopWorkers();
    }

}

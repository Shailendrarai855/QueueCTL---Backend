package com.QueueCTL.QueueCTL.commands;

import com.QueueCTL.QueueCTL.services.CommandService;
import com.QueueCTL.QueueCTL.services.WorkerService;
import lombok.RequiredArgsConstructor;
import org.springframework.shell.command.annotation.Command;
import org.springframework.shell.standard.ShellComponent;
import org.springframework.shell.standard.ShellMethod;
import org.springframework.shell.standard.ShellOption;

import java.util.List;
import java.util.Map;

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
         workerService.startWorkers(count);
         return "Workers are working.";
    }

    @ShellMethod( key = {"queuectl worker stop"},  value = "Stop all workers gracefully")
    public String stopWorkers() {
         workerService.stopWorkers();
         return "Workers stopped";
    }

    @ShellMethod(key = {"queuectl status"}, value = "Show status")
    public Map<String, Object> getStatus(){
        return commandService.getStatus();
    }

    @ShellMethod(key = "queuectl list --status ", value = "filter jobs by status")
    public List<Map<String, Object>> listJobs(@ShellOption(help = "Job JSON data") String status){
        return commandService.listJobs(status);
    }

    @ShellMethod(key = "queuectl dlq list", value = "Give the list of Dead jobs")
    public List<Map<String, Object>> listDlqJobs(){
        return commandService.listDlqJobs();
    }

    @ShellMethod(key = "queuectl dlq retry ", value = "Retry a specific dead job")
    public String retryDlqJob(@ShellOption(help = "Job ID") Long jobId){
        return commandService.retryDlqJob(jobId);
    }

    @ShellMethod(key = "queuectl dlq retry-all", value = "Retry all dead jobs")
    public String retryAllDlqJobs(){
        return commandService.retryAllDlqJobs();
    }

    @ShellMethod(key = "queuectl config set", value = "Set configuration value")
    public String setConfig(
            @ShellOption(help = "Config key (max-retries or base-backoff)") String key,
            @ShellOption(help = "Config value") String value){
        return commandService.setConfig(key, value);
    }

//    @ShellMethod(key = "queuectl config get", value = "Get current configuration")
//    public Map<String, Object> getConfig(){
//        return commandService.getConfig();
//    }

}

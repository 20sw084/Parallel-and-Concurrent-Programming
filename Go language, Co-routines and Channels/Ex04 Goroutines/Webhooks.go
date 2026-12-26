package main

import (
    "fmt"
    "time"
)

// Job request contains data and a private response channel
type Job struct {
    data     string
    webhook  chan string
}

// Server: receives jobs and processes them
func server(requests chan Job) {
    for job := range requests {
        fmt.Println("Server received job:", job.data)

        // Simulate a long-running task
        go func(j Job) {
            time.Sleep(3 * time.Second)

            // Send completion notification to the client
            j.webhook <- "Job completed: " + j.data
        }(job)
    }
}

// Client: submits a job and continues working
func client(requests chan Job) {
    // Create a private webhook channel
    webhook := make(chan string)

    // Submit job with its private webhook
    job := Job{
        data:    "Process some data",
        webhook: webhook,
    }

    requests <- job

    fmt.Println("Client: Job submitted!")

    // Continue working without waiting for server
    for i := 1; i <= 5; i++ {
        fmt.Println("Client: Doing other work...", i)
        time.Sleep(500 * time.Millisecond)
    }

    // Receive the server's callback
    result := <-webhook

    fmt.Println("Client received callback:", result)
}

func main() {
    requests := make(chan Job)

    // Start server
    go server(requests)

    // Start client
    client(requests)
}


/*
Result:

Server received job: Process some data
Client: Job submitted!
Client: Doing other work... 1
Client: Doing other work... 2
Client: Doing other work... 3
Client: Doing other work... 4
Client: Doing other work... 5
Client received callback: Job completed: Process some data

Program exited.
*/

package main

import (
    "fmt"
    "math/rand"
    "time"
)

const N = 10_000_000

// Represents one 2D point
type Point struct {
    x, y float64
}

// Producer: generates N points (2*N random floats)
func producer(points chan<- Point) {
    random := rand.New(rand.NewSource(time.Now().UnixNano()))

    for i := 0; i < N; i++ {
        x := random.Float64()*2 - 1
        y := random.Float64()*2 - 1

        points <- Point{x, y}
    }

    close(points)
}

// Consumer: receives N/2 points and counts those inside the circle
func consumer(points <-chan Point, results chan<- int) {
    inside := 0

    for i := 0; i < N/2; i++ {
        p := <-points

        if p.x*p.x + p.y*p.y <= 1.0 {
            inside++
        }
    }

    results <- inside
}

func main() {
    points := make(chan Point)
    results := make(chan int, 2)

    start := time.Now()

    // Start producer
    go producer(points)

    // Start two consumers
    go consumer(points, results)
    go consumer(points, results)

    // Receive results from both consumers
    inside1 := <-results
    inside2 := <-results

    // Calculate total points inside the circle
    totalInside := inside1 + inside2

    pi := 4.0 * float64(totalInside) / float64(N)

    fmt.Println("Total points:", N)
    fmt.Println("Points inside circle:", totalInside)
    fmt.Printf("Estimated PI: %.10f\n", pi)

    fmt.Printf("Execution time: %.3f ms\n",
        float64(time.Since(start).Microseconds())/1000)
}



/*
Results:

Total points: 10000000
Points inside circle: 7851206
Estimated PI: 3.1404824000
Execution time: 0.000 ms

Program exited.
*/

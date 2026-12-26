package main

import "fmt"

// Goroutine 1: Generates numbers and sends them through a channel
func generate(ch chan<- int) {
	for i := 0; i <= 40; i++ {
		if i%10 == 0 {
			ch <- 100
		} else {
			ch <- i
		}
	}
	close(ch)
}

// Goroutine 2: Receives numbers and calculates moving average
func movingAverage(input <-chan int, output chan<- float64) {
	var previous1, previous2 int
	count := 0

	for current := range input {
		count++

		if count >= 3 {
			avg := float64(previous1+previous2+current) / 3.0
			output <- avg
		}

		previous2 = previous1
		previous1 = current
	}

	close(output)
}

func main() {
	input := make(chan int)
	output := make(chan float64)

	// Start the two Goroutines
	go generate(input)
	go movingAverage(input, output)

	// Receive and print results
	for avg := range output {
		fmt.Printf("Moving Average: %.2f\n", avg)
	}
}






/*
Results:

Moving Average: 34.33
Moving Average: 2.00
Moving Average: 3.00
Moving Average: 4.00
Moving Average: 5.00
Moving Average: 6.00
Moving Average: 7.00
Moving Average: 8.00
Moving Average: 39.00
Moving Average: 40.00
Moving Average: 41.00
Moving Average: 12.00
Moving Average: 13.00
Moving Average: 14.00
Moving Average: 15.00
Moving Average: 16.00
Moving Average: 17.00
Moving Average: 18.00
Moving Average: 45.67
Moving Average: 46.67
Moving Average: 47.67
Moving Average: 22.00
Moving Average: 23.00
Moving Average: 24.00
Moving Average: 25.00
Moving Average: 26.00
Moving Average: 27.00
Moving Average: 28.00
Moving Average: 52.33
Moving Average: 53.33
Moving Average: 54.33
Moving Average: 32.00
Moving Average: 33.00
Moving Average: 34.00
Moving Average: 35.00
Moving Average: 36.00
Moving Average: 37.00
Moving Average: 38.00
Moving Average: 59.00

Program exited.
*/

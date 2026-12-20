## Getting Started

The `threadpool` example shows how to build a simple threadpool. Note the selection of datastructure for the queue: it needs to be typesafe!

The `workstealing` example shows how to design a workstealing runtime, in which each thread has its own double-ended task queue (deque). This approach reduces the contention on the single queue on the previous approach. Now, each thread can push and pop tasks from its own queue with minimal conflicts (they only exist when another thread steals and the size of its queue is <=1).
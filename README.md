# CloudSim Task Scheduling Simulator

A CloudSim-based project that explores task scheduling strategies for cloud computing by implementing custom scheduling logic inside a CloudSim broker.

The project compares different approaches to assigning cloudlets (tasks) to virtual machines (VMs), with an emphasis on minimizing execution time and balancing computational load.

## Features

- Custom CloudSim broker (`CustomSchedulerBroker`)
- Genetic Algorithm (GA) based VM assignment
- Round Robin scheduling simulation
- Automatic simulation report including:
  - Execution time
  - Waiting time
  - Completion time
  - Makespan

---

## Project Structure

```
TaskSchedulingSimulation.java
    Main simulation entry point

CustomSchedulerBroker.java
    Custom broker implementing scheduling strategies
```

---

## Scheduling Strategies

### 1. Genetic Algorithm (GA)

The Genetic Algorithm searches for an efficient cloudlet-to-VM assignment using an evolutionary optimization process.

Implemented components include:

- Random population initialization
- Tournament selection
- Single-point crossover
- Mutation
- Makespan-based fitness evaluation

The fitness function minimizes the maximum workload assigned to any VM:

```
Fitness = max(Σ CloudletLength / VM_MIPS)
```

After evolution, the best chromosome is used to assign each cloudlet to a VM before the simulation starts.

---

### 2. Round Robin (Broker-Level Simulation)

The project also includes a Round Robin scheduling simulation.

The implementation:

- creates a ready queue of cloudlets,
- simulates time-quantum execution,
- tracks remaining cloudlet lengths,
- rotates unfinished cloudlets through the queue,
- estimates VM execution times and makespan.

**Important**

This implementation **does not modify CloudSim's internal execution engine**.

Instead, it performs a broker-level simulation of Round Robin scheduling before cloudlets are submitted to CloudSim. Since CloudSim receives each cloudlet only once, the framework ultimately executes cloudlets according to the configured VM scheduler (`CloudletSchedulerSpaceShared`) rather than true preemptive Round Robin.

Therefore, the Round Robin component should be viewed as an experimental scheduling simulation rather than a complete operating-system-style Round Robin scheduler.

---

## Simulation Configuration

### Datacenter

- 1 Datacenter
- 1 Host
- 8 Processing Elements (PEs)
- SpaceShared VM Scheduler

### Virtual Machines

- 8 Virtual Machines
- Random MIPS: **1000–4000**
- 4096 MB RAM
- 10000 MB storage
- Xen VMM

### Cloudlets

- 40 Cloudlets
- Random length: **1000–10000 Million Instructions (MI)**
- Full CPU utilization model

---

## Performance Metrics

After each simulation the following metrics are reported:

- Cloudlet execution time
- Waiting time
- Completion time
- Overall makespan

---

## Requirements

- Java
- CloudSim

---

## Notes

This project was developed for educational and research purposes to study task scheduling techniques in CloudSim.

The Genetic Algorithm performs actual cloudlet-to-VM assignment before execution.

The Round Robin implementation is intended to demonstrate and evaluate broker-level scheduling behavior and should not be interpreted as a full implementation of CloudSim's internal preemptive scheduling mechanism.
package org.cloudbus.cloudsim.examples;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.DatacenterBroker;
import org.cloudbus.cloudsim.Vm;

@SuppressWarnings("unused")
public class CustomSchedulerBroker extends DatacenterBroker {

    private String schedulingStrategy;
    private Random rand = new Random();

    public CustomSchedulerBroker(String name, String strategy) throws Exception {
        super(name);
        this.schedulingStrategy = strategy.toUpperCase();
    }

    @Override
    protected void submitCloudlets() {
        List<Cloudlet> cloudletList = getCloudletList();
        List<Vm> vmList = getVmsCreatedList();

        if (vmList.isEmpty()) {
            System.out.println("No VMs available for scheduling!");
            return;
        }

        System.out.println("======= Scheduling Cloudlets using " + schedulingStrategy + " Strategy =======");

        if (schedulingStrategy.equals("GENETIC")) {
            runGeneticAlgorithm(cloudletList, vmList);
        }  else if (schedulingStrategy.equals("ROUND_ROBIN")) {
            double timeQuantum = 0.001; //quantum
            
            List<Cloudlet> readyQueue = new ArrayList<>(cloudletList);
            double[] vmCurrentTimes = new double[vmList.size()];
            
            double[] remainingLengths = new double[cloudletList.size()];
            for (int i = 0; i < cloudletList.size(); i++) {
                remainingLengths[i] = cloudletList.get(i).getCloudletLength();
            }

            int vmSelector = 0;

            while (!readyQueue.isEmpty()) {
                Cloudlet currentCloudlet = readyQueue.remove(0);
                int cloudletIdx = cloudletList.indexOf(currentCloudlet);
                
                int currentVmIndex = vmSelector;
                Vm assignedVm = vmList.get(currentVmIndex);
                currentCloudlet.setVmId(assignedVm.getId());
                
                double instructionsPerQuantum = assignedVm.getMips() * timeQuantum;
                
                if (remainingLengths[cloudletIdx] <= instructionsPerQuantum) {

                    double executionTime = remainingLengths[cloudletIdx] / assignedVm.getMips();
                    vmCurrentTimes[currentVmIndex] += executionTime;
                    remainingLengths[cloudletIdx] = 0;
                    
                    System.out.println("RR Execution: Cloudlet #" + currentCloudlet.getCloudletId() + 
                                       " FINISHED on VM #" + assignedVm.getId() + " at " + vmCurrentTimes[currentVmIndex] + "s");
                } else {

                    remainingLengths[cloudletIdx] -= instructionsPerQuantum;
                    vmCurrentTimes[currentVmIndex] += timeQuantum;
                    
                    System.out.println("RR Execution: Cloudlet #" + currentCloudlet.getCloudletId() + 
                                       " PREEMPTED on VM #" + assignedVm.getId() + ". Remaining: " + remainingLengths[cloudletIdx]);
                    
                    readyQueue.add(currentCloudlet);
                }

                vmSelector = (vmSelector + 1) % vmList.size();
            }

            double rrMakespan = 0;
            for (double time : vmCurrentTimes) {
                if (time > rrMakespan) rrMakespan = time;
            }
            System.out.println("======= Round Robin Real Execution Makespan: " + rrMakespan + " seconds =======");
        }

        for (Cloudlet cloudlet : cloudletList) {
            sendNow(getVmsToDatacentersMap().get(cloudlet.getVmId()), 
                    org.cloudbus.cloudsim.core.CloudSimTags.CLOUDLET_SUBMIT, cloudlet);
        }
        getCloudletSubmittedList().addAll(cloudletList);
        cloudletList.clear();
    }

    private void runGeneticAlgorithm(List<Cloudlet> cloudlets, List<Vm> vms) {
        int populationSize = 20;  
        int generations = 50;     
        
        //random initalization
        int[][] population = new int[populationSize][cloudlets.size()];
        for (int i = 0; i < populationSize; i++) {
            for (int j = 0; j < cloudlets.size(); j++) {
                population[i][j] = rand.nextInt(vms.size()); 
            }
        }

        //generation evolution
        for (int g = 0; g < generations; g++) {
            int[][] nextPopulation = new int[populationSize][cloudlets.size()];
            
            for (int i = 0; i < populationSize; i += 2) {
                //select parents
                int[] parent1 = selectParentTournament(population, cloudlets, vms);
                int[] parent2 = selectParentTournament(population, cloudlets, vms);
                
                int[] child1 = new int[cloudlets.size()];
                int[] child2 = new int[cloudlets.size()];
                int crossoverPoint = cloudlets.size() / 2;
                
                //crossover
                
                for (int j = 0; j < cloudlets.size(); j++) {
                    if (j < crossoverPoint) {
                        child1[j] = parent1[j];
                        child2[j] = parent2[j];
                    } else {
                        child1[j] = parent2[j];
                        child2[j] = parent1[j];
                    }
                }
                
                //mutation
                if (rand.nextDouble() < 0.1) { 
                    child1[rand.nextInt(cloudlets.size())] = rand.nextInt(vms.size());
                    child2[rand.nextInt(cloudlets.size())] = rand.nextInt(vms.size());
                }
                
                nextPopulation[i] = child1;
                if (i + 1 < populationSize) {
                    nextPopulation[i + 1] = child2;
                }
            }
            population = nextPopulation; //replace old generation with new one
        }

        //best chromosome among all
        int[] bestChromosome = population[0];
        double bestFitness = evaluateFitness(bestChromosome, cloudlets, vms);
        
        for (int i = 1; i < populationSize; i++) {
            double fitness = evaluateFitness(population[i], cloudlets, vms);
            if (fitness < bestFitness) { 
                bestFitness = fitness;
                bestChromosome = population[i];
            }
        }

        //assign tasks to machines
        for (int j = 0; j < cloudlets.size(); j++) {
            int assignedVmIndex = bestChromosome[j];
            cloudlets.get(j).setVmId(vms.get(assignedVmIndex).getId());
            System.out.println("GA Final Assignment: Cloudlet #" + cloudlets.get(j).getCloudletId() + " -> VM #" + vms.get(assignedVmIndex).getId());
        }
    }

    //select best parents
    private int[] selectParentTournament(int[][] population, List<Cloudlet> cloudlets, List<Vm> vms) {
        int tournamentSize = 3; 
        int bestIndex = rand.nextInt(population.length);
        double bestFit = evaluateFitness(population[bestIndex], cloudlets, vms);
        
        for (int i = 1; i < tournamentSize; i++) {
            int currentIndex = rand.nextInt(population.length);
            double currentFit = evaluateFitness(population[currentIndex], cloudlets, vms);
            if (currentFit < bestFit) {
                bestFit = currentFit;
                bestIndex = currentIndex;
            }
        }
        return population[bestIndex];
    }


    private double evaluateFitness(int[] chromosome, List<Cloudlet> cloudlets, List<Vm> vms) {
        double[] vmLoads = new double[vms.size()];
        for (int j = 0; j < cloudlets.size(); j++) {
            int vmIndex = chromosome[j];
                                //exe time(PS) = cloudlet length(MI) / VM MIPS 
            vmLoads[vmIndex] += (double) cloudlets.get(j).getCloudletLength() / vms.get(vmIndex).getMips();
        }
        double maxLoad = 0;
        for (double load : vmLoads) {
            if (load > maxLoad) maxLoad = load;
        }
        return maxLoad;
    }
}
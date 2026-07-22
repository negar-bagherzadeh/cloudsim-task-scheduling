package org.cloudbus.cloudsim.examples;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

public class TaskSchedulingSimulation {
@SuppressWarnings("unused")

    public static void main(String[] args) {
        System.out.println("Starting CloudSim Task Scheduling Scenario...");
        Random rand = new Random();

        try {
            int numUsers = 1;
            Calendar calendar = Calendar.getInstance();
            boolean traceFlag = false;
            CloudSim.init(numUsers, calendar, traceFlag);

            Datacenter datacenter0 = createDatacenter("Datacenter_0");

            String chosenStrategy = "GENETIC"; 
            CustomSchedulerBroker broker = new CustomSchedulerBroker("My_Custom_Broker", chosenStrategy);
            int brokerId = broker.getId();

            List<Vm> vms = new ArrayList<>();
            int numVms = 8;
            for (int i = 0; i < numVms; i++) {
                int vmId = i;
                int mips = 1000 + rand.nextInt(3001); // 1000 to 4000 MIPS
                long size = 10000;
                int ram = 4096; 
                long bw = 10000;
                int pesNumber = 1;
                String vmm = "Xen";

                vms.add(new Vm(vmId, brokerId, mips, pesNumber, ram, bw, size, vmm, new CloudletSchedulerSpaceShared()));
            }
            broker.submitVmList(vms);

            List<Cloudlet> cloudlets = new ArrayList<>();
            int numCloudlets = 40;
            long fileSize = 300;
            long outputSize = 300;
            UtilizationModel utilizationModel = new UtilizationModelFull();

            for (int i = 0; i < numCloudlets; i++) {
                int cloudletId = i;
                long length = 1000 + rand.nextInt(9001); // 1000 to 10000 MI
                int pesNumber = 1;

                Cloudlet cl = new Cloudlet(cloudletId, length, pesNumber, fileSize, outputSize, utilizationModel, utilizationModel, utilizationModel);
                cl.setUserId(brokerId);
                cloudlets.add(cl);
            }
            broker.submitCloudletList(cloudlets);

            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            List<Cloudlet> receivedList = broker.getCloudletReceivedList();
            printReport(receivedList, chosenStrategy);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Datacenter createDatacenter(String name) throws Exception {
        List<Host> hostList = new ArrayList<>();
        List<Pe> peList = new ArrayList<>();
        
        int numCores = 8;
        for (int i = 0; i < numCores; i++) {
            peList.add(new Pe(i, new PeProvisionerSimple(10000)));
        }

        int hostId = 0;
        int ram = 65536; 
        long storage = 1000000;
        long bw = 100000;

        hostList.add(new Host(hostId, new RamProvisionerSimple(ram), new BwProvisionerSimple(bw), storage, peList, new VmSchedulerSpaceShared(peList)));

        DatacenterCharacteristics characteristics = new DatacenterCharacteristics("x86", "Linux", "Xen", hostList, 10.0, 3.0, 0.05, 0.001, 0.0);
        return new Datacenter(name, characteristics, new VmAllocationPolicySimple(hostList), new LinkedList<>(), 0);
    }

    private static void printReport(List<Cloudlet> list, String strategy) {
        DecimalFormat dft = new DecimalFormat("###.##");
        double maxFinishTime = 0;

        System.out.println("\n=========================== SIMULATION PERFORMANCE REPORT ===========================");
        System.out.println("Strategy Applied: " + strategy);
        System.out.println("Cloudlet ID\tStatus\tVM ID\tExecution Time\tWaiting Time\tCompletion Time");

        for (Cloudlet cl : list) {
            if (cl.getCloudletStatus() == Cloudlet.SUCCESS) {
                double waitTime = cl.getExecStartTime();
                double compTime = cl.getFinishTime();
                double execTime = compTime - waitTime;

                if (compTime > maxFinishTime) {
                    maxFinishTime = compTime;
                }

                System.out.println(cl.getCloudletId() + "\t\tSUCCESS\tVM " + cl.getVmId() + "\t" + dft.format(execTime) + "\t\t" + dft.format(waitTime) + "\t\t" + dft.format(compTime));
            }
        }
        System.out.println("=====================================================================================");
        System.out.println("TOTAL MAKESPAN (Total Execution Time): " + dft.format(maxFinishTime) + " seconds");
        System.out.println("=====================================================================================");
    }
}
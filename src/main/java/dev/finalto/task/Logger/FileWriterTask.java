package dev.finalto.task.Logger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;


/**
 * FileLogger consumer and internal class : This class drains the queue and writes the logs to the file.
 * This class runs on a single dedicated thread and exits when it receives the "poison pill"  or when its
 * thread is interrupted. A Per-line flush ensures every log is on file before the next is processed.
 */

public class FileWriterTask implements Runnable {

    private final BufferedWriter writer;
    private final BlockingQueue<String> dataQueue;
    private final String poison;


    public FileWriterTask(BlockingQueue<String> dataQueue, BufferedWriter writer, String poison) {

        this.writer = writer;
        this.dataQueue = dataQueue;
        this.poison = poison;
    }


    @Override
    public void run() {
        writeLog();
    }


    public void writeLog() {
        while (true) {
            try {
                String log = dataQueue.take();


                // Used to check the actual reference of the poison pill so that  the user doesn't
                // accidentally "poison" the logger :)
                if (log == poison) {
                    break;
                }


                writer.write(log);
                writer.newLine();
                writer.flush();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (IOException ex) {
                System.err.println("FileWriter: error in writing to file " + ex.getMessage());
            }
        }
    }


}

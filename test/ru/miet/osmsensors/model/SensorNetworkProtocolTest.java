package ru.miet.osmsensors.model;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SensorNetworkProtocolTest {
    @Test
    void existingProtocolRegressionChecks() throws Exception {
        NetworkCheck.main(new String[0]);
    }

    @Test
    void rejectsTrailingBytesAndImpossibleRecordCountEvenWithMatchingCrc() throws Exception {
        byte[] frame = SensorNetworkProtocol.encode(new SensorNetworkProtocol.Packet(List.of()));
        assertThrows(SensorNetworkProtocol.ProtocolException.class,
                () -> SensorNetworkProtocol.decode(Arrays.copyOf(frame, frame.length + 1)));
        for (int count : new int[] {-1, 1, SensorNetworkProtocol.MAX_RECORDS + 1}) {
            ByteBuffer.wrap(frame).putInt(12, count);
            long crc = SensorNetworkProtocol.crc32(Arrays.copyOfRange(frame, 4, frame.length - 4));
            ByteBuffer.wrap(frame).putInt(frame.length - 4, (int) crc);
            assertThrows(SensorNetworkProtocol.ProtocolException.class, () -> SensorNetworkProtocol.decode(frame));
        }
    }

    @Test
    void checksMaximumRecordCountAndMissingCsv(@TempDir Path temp) throws Exception {
        Sensor[] sensors = new SensorFactory(new java.util.Random(1)).createSensors(SensorNetworkProtocol.MAX_RECORDS + 1);
        assertThrows(IllegalArgumentException.class, () -> SensorNetworkProtocol.fromSensors(sensors, 1));
        assertThrows(IllegalArgumentException.class, () -> SensorNetworkProtocol.fromSensors(new Sensor[0], -1));
        var packet = SensorNetworkProtocol.fromSensors(Arrays.copyOf(sensors, sensors.length - 1), 1);
        assertEquals(SensorNetworkProtocol.MAX_RECORDS,
                SensorNetworkProtocol.decode(SensorNetworkProtocol.encode(packet)).getReadings().size());
        assertThrows(NoSuchFileException.class,
                () -> SensorNetworkProtocol.fromFile(new SensorFileRepository(temp.resolve("missing.csv")), 1));
    }

    @Test
    void preservesBatchOrderingForEqualTimestampsAndRejectsBadPacketBeforeMutation() throws Exception {
        SensorStorage storage = new SensorStorage(1);
        Sensor template = SensorStorageTest.temperature(7, 30);
        var first = new SensorNetworkProtocol.Reading(template, 10);
        template.setValue(60);
        var second = new SensorNetworkProtocol.Reading(template, 10);
        var packet = new SensorNetworkProtocol.Packet(List.of(first, second));
        assertEquals(List.of(WriteResult.ADDED, WriteResult.UPDATED), SensorNetworkProtocol.apply(packet, storage));
        assertEquals(60, storage.getById(7).getValue());
        second.getSensor().setValue(0);
        assertEquals(60, second.getSensor().getValue());
        byte[] damaged = SensorNetworkProtocol.encode(packet);
        damaged[damaged.length - 1] ^= 1;
        assertThrows(SensorNetworkProtocol.ChecksumException.class,
                () -> SensorNetworkProtocol.receiveInto(new ByteArrayInputStream(damaged), storage));
        assertEquals(60, storage.getById(7).getValue());
    }
}

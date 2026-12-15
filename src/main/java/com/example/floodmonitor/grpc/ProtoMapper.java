package com.example.floodmonitor.grpc;
import com.example.floodmonitor.transport.*;
import com.google.protobuf.Timestamp;
import java.time.Instant;
public final class ProtoMapper {
 private ProtoMapper() {}
 public static Timestamp timestamp(Instant i) { return Timestamp.newBuilder().setSeconds(i.getEpochSecond()).setNanos(i.getNano()).build(); }
 public static Instant instant(Timestamp t) {
  if(t.getNanos()<0 || t.getNanos()>999999999 || t.getSeconds() < -62135596800L || t.getSeconds()>253402300799L) throw new IllegalArgumentException("Invalid timestamp");
  return Instant.ofEpochSecond(t.getSeconds(),t.getNanos());
 }
 public static com.example.floodmonitor.model.WarningLevel filter(WarningLevel w) {
  if(w==WarningLevel.UNRECOGNIZED || w==WarningLevel.WARNING_LEVEL_UNSPECIFIED) throw new IllegalArgumentException("Invalid warning filter");
  return com.example.floodmonitor.model.WarningLevel.valueOf(w.name().substring(14));
 }
 public static Station station(com.example.floodmonitor.model.Station s) {
  return Station.newBuilder().setId(s.id()).setName(s.name()).setRiver(s.river()).setLocation(Location.newBuilder().setLatitude(s.location().latitude()).setLongitude(s.location().longitude())).setNormalWaterLevel(s.normalWaterLevel()).setWarningWaterLevel(s.warningWaterLevel()).setCriticalWaterLevel(s.criticalWaterLevel()).setIsActive(s.isActive()).build();
 }
 public static Measurement measurement(com.example.floodmonitor.model.Measurement m) { return measurement(m,m.warningLevel()); }
 public static Measurement measurement(com.example.floodmonitor.model.Measurement m, com.example.floodmonitor.model.WarningLevel w) {
  return Measurement.newBuilder().setStationId(m.stationId()).setTimestamp(timestamp(m.timestamp())).setWaterLevel(m.waterLevel()).setFlowRate(m.flowRate()).setRainfall(m.rainfall()).setTemperature(m.temperature()).setBatteryLevel(m.batteryLevel()).setStatus(StationStatus.valueOf("STATION_STATUS_"+m.status().name())).setWarningLevel(WarningLevel.valueOf("WARNING_LEVEL_"+w.name())).build();
 }
}

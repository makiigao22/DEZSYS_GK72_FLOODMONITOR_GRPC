package com.example.floodmonitor.grpc;
import io.grpc.Status;
import java.util.NoSuchElementException;
final class GrpcErrors {
 static RuntimeException map(Exception e) {
  if(e instanceof IllegalArgumentException) return Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException();
  if(e instanceof NoSuchElementException) return Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException();
  return Status.INTERNAL.withDescription("Internal server error").asRuntimeException();
 }
}

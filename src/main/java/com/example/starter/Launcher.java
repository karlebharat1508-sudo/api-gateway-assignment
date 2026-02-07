package com.example.starter;

public class Launcher {
  public static void main(String[] args) {
    io.vertx.core.Launcher.executeCommand("run","com.example.starter.MainVerticle");
  }
}

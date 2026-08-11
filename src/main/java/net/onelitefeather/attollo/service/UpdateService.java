package net.onelitefeather.attollo.service;

import net.kyori.adventure.audience.Audience;

public interface UpdateService extends Runnable {
   void startUpdateCheck();

   void notifyAudience(Audience var1);

   void shutdown();

   String getPermission();
}

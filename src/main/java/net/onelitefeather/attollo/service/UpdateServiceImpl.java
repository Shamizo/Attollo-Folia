package net.onelitefeather.attollo.service;

import com.github.zafarkhaja.semver.Version;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.concurrent.TimeUnit;
import net.onelitefeather.attollo.Attollo;
import net.onelitefeather.attollo.utils.LoggerAudience;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class UpdateServiceImpl implements UpdateService {
   private static final String UPDATE_PERMISSION = "attollo.update";
   private static final String NOTIFY_PLAYER_UPDATE_MESSAGE = "<yellow><download_url>Your version (<local_version>) is older than our latest published version (<remote_version>).\nPlease update as soon as possible to get continued support. Or click me to get on the download page!".trim();
   private static final String NOTIFY_CONSOLE_UPDATE_MESSAGE = "<yellow>Your version (<local_version>) is older than our latest published version (<remote_version>).\nPlease update as soon as possible to get continued support. Or use this link <download_url>.\n".trim();
   private static final String DOWNLOAD_URL = "https://hangar.papermc.io/OneLiteFeather/Attollo/versions/%s";
   private static final Logger LOGGER = LoggerFactory.getLogger(UpdateServiceImpl.class);
   private static final long UPDATE_CHECK_INTERVAL_TICKS = Long.getLong("ATTOLLO_UPDATE_SERVICE_SCHEDULE", 216000L);
   private static final HttpRequest LATEST_RELEASE_VERSION_REQUEST = HttpRequest.newBuilder().uri(URI.create("https://hangar.papermc.io/api/v1/projects/Attollo/latestrelease")).GET().build();
   private final Attollo plugin;
   private final LoggerAudience loggerAudience;
   private final Version localVersion;
   private ScheduledTask scheduler;
   private Version remoteVersion;

   public UpdateServiceImpl(Attollo plugin, LoggerAudience loggerAudience) {
      this.plugin = plugin;
      this.localVersion = Version.parse(plugin.getPluginMeta().getVersion());
      this.loggerAudience = loggerAudience;
   }

    public void startUpdateCheck() {
        this.scheduler = Bukkit.getAsyncScheduler().runAtFixedRate(this.plugin, task -> this.run(), 0L, UPDATE_CHECK_INTERVAL_TICKS * 50L, TimeUnit.MILLISECONDS);
    }

   public void notifyAudience(Audience audience) {
      if (this.remoteVersion != null && this.remoteVersion.isHigherThan(this.localVersion)) {
         if (audience instanceof LoggerAudience) {
            MiniMessage var2 = MiniMessage.miniMessage();
            String var3 = NOTIFY_CONSOLE_UPDATE_MESSAGE;
            TagResolver[] var4 = new TagResolver[]{Placeholder.component("local_version", Component.text(this.localVersion.toString())), Placeholder.component("remote_version", Component.text(this.remoteVersion.toString())), null};
            String var5 = "https://hangar.papermc.io/OneLiteFeather/Attollo/versions/%s";
            var4[2] = Placeholder.component("download_url", Component.text(String.format(this.remoteVersion.toString())));
            audience.sendMessage(var2.deserialize(var3, var4));
         } else {
            MiniMessage var10001 = MiniMessage.miniMessage();
            String var10002 = NOTIFY_PLAYER_UPDATE_MESSAGE;
            TagResolver[] var10003 = new TagResolver[]{Placeholder.component("local_version", Component.text(this.localVersion.toString())), Placeholder.component("remote_version", Component.text(this.remoteVersion.toString())), null};
            String var10007 = "https://hangar.papermc.io/OneLiteFeather/Attollo/versions/%s";
            var10003[2] = Placeholder.component("download_url", Component.text(String.format(this.remoteVersion.toString())));
            audience.sendMessage(var10001.deserialize(var10002, var10003).clickEvent(ClickEvent.openUrl("https://hangar.papermc.io/OneLiteFeather/Attollo/versions/%s".formatted(this.remoteVersion.toString()))));
         }
      }
   }

    public void shutdown() {
        if (this.scheduler != null) {
            this.scheduler.cancel();
        }
    }

   public String getPermission() {
      return "attollo.update";
   }

   public void run() {
      this.remoteVersion = this.getNewerVersion();
      if (this.remoteVersion != null) {
         for(Player player : Bukkit.getOnlinePlayers()) {
            if (player.isOp() || player.hasPermission("attollo.update")) {
               this.notifyAudience(player);
            }
         }

         this.notifyAudience(this.loggerAudience);
      }
   }

   private Version getNewerVersion() {
      try {
         HttpClient hangarClient = HttpClient.newBuilder().build();

         Version var4;
         label59: {
            Version remoteVersion;
            label65: {
               try {
                  HttpResponse<String> httpResponse = hangarClient.send(LATEST_RELEASE_VERSION_REQUEST, BodyHandlers.ofString());
                  if (httpResponse.statusCode() != 200) {
                     remoteVersion = null;
                     break label65;
                  }

                  remoteVersion = Version.parse((String)httpResponse.body());
                  if (remoteVersion.isHigherThan(this.localVersion)) {
                     var4 = remoteVersion;
                     break label59;
                  }
               } catch (Throwable var6) {
                  if (hangarClient != null) {
                     try {
                        hangarClient.close();
                     } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                     }
                  }

                  throw var6;
               }

               if (hangarClient != null) {
                  hangarClient.close();
               }

               return null;
            }

            if (hangarClient != null) {
               hangarClient.close();
            }

            return remoteVersion;
         }

         if (hangarClient != null) {
            hangarClient.close();
         }

         return var4;
      } catch (InterruptedException | IOException e) {
         LOGGER.error("Something went wrong to check updates", e);
         return null;
      }
   }
}

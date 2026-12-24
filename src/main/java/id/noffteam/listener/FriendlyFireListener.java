package id.noffteam.listener;

import id.noffteam.team.TeamManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * Listener for anti friendly fire: cancels damage between members of the same team.
 */
public class FriendlyFireListener implements Listener {

    private final TeamManager teamManager;

    public FriendlyFireListener(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = findAttacker(event.getDamageSource().getCausingEntity());
        if (attacker == null) {
            attacker = findAttacker(event.getDamageSource().getDirectEntity());
        }
        if (attacker == null && event instanceof EntityDamageByEntityEvent entityEvent) {
            attacker = findAttacker(entityEvent.getDamager());
        }
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }

        if (teamManager.areInSameTeam(attacker.getUniqueId(), victim.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendActionBar(Component.text("You cannot attack your teammate!", NamedTextColor.RED));
        }
    }

    private Player findAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }

        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player player) {
            return player;
        }

        return null;
    }
}

package id.noffteam.listener;

import id.noffteam.team.TeamManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.projectiles.ProjectileSource;

/**
 * Listener for anti friendly fire: cancels damage between members of the same team.
 */
public class FriendlyFireListener implements Listener {

    private final TeamManager teamManager;

    public FriendlyFireListener(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    /**
     * Anti friendly-fire: jika attacker dan victim satu tim, cancel damage.
     * Handle serangan langsung (melee) dan projectile (panah, trident, dll).
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        // Victim must be a player
        Entity victimEntity = event.getEntity();
        if (!(victimEntity instanceof Player victim)) {
            return;
        }

        // Identify attacker
        Player attacker = getAttackerPlayer(event.getDamager());
        if (attacker == null) {
            return; // Not damage caused by a player
        }

        // Ignore self damage
        if (attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }

        // Check if they are in the same team
        if (teamManager.areInSameTeam(attacker.getUniqueId(), victim.getUniqueId())) {
            event.setCancelled(true);
            attacker.sendActionBar(Component.text("You cannot attack your teammate!", NamedTextColor.RED));
        }
    }

    /**
     * Get the attacking player from the damager entity.
     * Handles direct player attacks and projectiles shot by players.
     */
    private Player getAttackerPlayer(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }

        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) {
                return player;
            }
        }

        return null;
    }
}

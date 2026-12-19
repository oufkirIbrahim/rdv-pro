/**
 * Module <b>notification</b> : l'envoi des confirmations et rappels (email, SMS) à partir des événements des autres modules.
 * <p>
 * Règle : les autres modules n'utilisent que les classes publiques à la racine de ce
 * package (son API). Les sous-packages (ex. {@code internal}) restent privés au module.
 * Spring Modulith / ArchUnit vérifiera ces règles en phase 2.
 */
package app.slotly.notification;

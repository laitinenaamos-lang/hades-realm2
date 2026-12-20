# HadesRealm (source, blur removed, Hades 1.5.3 link)

Build: mvn package   (Java 21, Paper 1.21.4, ProtocolLib 5.3.0)

Changes vs the HadesRealm-1.0.0.jar you sent
- Blur.java removed (ghost afterimages crashed 1.21.4 clients: DataItem -> DataValue ClassCastException).
- NameTags.java = old Blur minus ghosts (name-tag teams, show-names, team(...) builder used by Lurkers).
- Lurkers.java / HadesRealmPlugin.java use NameTags.
- RealmState.java: HadesMedallion 1.5.x has no isVanished(Player). It now reads Hades's own
  "vanished" HashSet<UUID> (covers medallion held, combat, SANITY LOCK, rep lock) instead of the
  old "holding medallion" fallback. Logs "Hades link: ..." on enable.

Everything else is the decompiled original (comments/formatting not preserved).

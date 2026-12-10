# Cria a barra de chefe (invisível) deste jogador. Chamada com zs:hud mac (id = UUID[0]).
$bossbar add zs:c$(id) ""
$bossbar set zs:c$(id) color white
$bossbar set zs:c$(id) style progress
$bossbar set zs:c$(id) value 0
$bossbar set zs:c$(id) players @s
tag @s add zs_cond

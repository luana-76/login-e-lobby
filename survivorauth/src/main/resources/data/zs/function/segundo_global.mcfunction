scoreboard players set #t zs_tick 0
execute store result score #dia zs_tmp run time query day
execute as @a[gamemode=!creative,gamemode=!spectator] at @s run function zs:segundo
# zumbis ouvem quem corre
function zs:zumbi/ouvir
# ZMB-03: zumbis perto de jogadores quebram portas e blocos fracos
execute as @e[type=#zs:zumbis,tag=zs_z] at @s run function zs:zumbi/quebrar

# Atualiza os feixes de armas e municao no chao
function zs:loot/indicadores

# Clima segue o ciclo normal (nada forcado)
function zs:clima/reaplicar

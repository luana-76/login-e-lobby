# Executa como o zumbi, na posição dele. Só age se houver jogador por perto.
scoreboard players set #bateu zs_tmp 0
execute if entity @p[distance=..6,gamemode=!creative,gamemode=!spectator] run function zs:zumbi/quebrar_perto
execute if score #bateu zs_tmp matches 0 run scoreboard players set @s zs_quebra 0

# Por jogador, por segundo: correr faz barulho. Quem correu nos últimos segundos é ouvido de mais longe.
tag @s remove zs_barulho
execute if score @s zs_corr matches 1.. run tag @s add zs_barulho
scoreboard players set @s zs_corr 0

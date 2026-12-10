# Por jogador, a cada segundo. Conta o tempo de noite e chama uma horda a cada 120 s.
execute store result score #hora zs_tmp run time query daytime
execute unless score #hora zs_tmp matches 13000..23000 run scoreboard players set @s zs_horda 0
execute if score #hora zs_tmp matches 13000..23000 run scoreboard players add @s zs_horda 1
execute if score @s zs_horda matches 120.. run function zs:zumbi/horda/chamar

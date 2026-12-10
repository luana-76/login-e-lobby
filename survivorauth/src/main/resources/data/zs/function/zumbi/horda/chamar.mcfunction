scoreboard players set @s zs_horda 0
# não chama mais zumbis se já há muitos por perto
execute store result score #c zs_tmp if entity @e[type=#zs:zumbis,distance=..64]
execute unless score #c zs_tmp matches 40.. run function zs:zumbi/horda/gerar

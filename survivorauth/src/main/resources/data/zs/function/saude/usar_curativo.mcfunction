scoreboard players set @s zs_usou 0
execute if score @s zs_sangue matches 1.. run function zs:saude/curar
execute unless score @s zs_sangue matches 1.. run tellraw @s [{"text":"\uE008","font":"zs:icones","color":"gray"},{"text":" "},{"text":"Você não está sangrando.","color":"gray"}]

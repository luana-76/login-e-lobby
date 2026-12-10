# Soro: hidrata, recupera um pouco de vida e tira a intoxicação.
advancement revoke @s only zs:usar_soro
scoreboard players add @s zs_sede 25
execute if score @s zs_sede matches 101.. run scoreboard players set @s zs_sede 100
effect give @s minecraft:regeneration 10 1 true
function zs:doenca/curar
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"O soro fez efeito.","color":"gray"}]

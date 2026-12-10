# Morfina: por 90 s você não sente a dor (sem lentidão e sem fraqueza) e leva um pouco menos de dano.
advancement revoke @s only zs:usar_morfina
scoreboard players set @s zs_morf 90
effect give @s minecraft:resistance 90 0 true
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"A dor passou por um tempo.","color":"gray"}]

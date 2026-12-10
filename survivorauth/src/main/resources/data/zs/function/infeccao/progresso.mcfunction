# A cada segundo. 1 a 59 s: sem sintomas. Depois os sintomas pioram; aos 300 s o jogador morre.
scoreboard players add @s zs_infec 1
execute if score @s zs_infec matches 60.. run effect give @s minecraft:weakness 3 0 true
execute if score @s zs_infec matches 120.. run effect give @s minecraft:slowness 3 0 true
execute if score @s zs_infec matches 300.. run function zs:infeccao/morrer
execute if score @s zs_infec matches 60 run effect give @s minecraft:hero_of_the_village infinite 1 true
execute if score @s zs_infec matches 180 run effect give @s minecraft:hero_of_the_village infinite 2 true

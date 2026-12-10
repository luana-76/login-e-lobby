# Pontos escolhidos pelos construtores: marcadores com a tag zs_spawn (/summon marker ~ ~ ~ {Tags:["zs_spawn"]}).
tag @s add zs_tp
execute as @e[type=minecraft:marker,tag=zs_spawn,sort=random,limit=1] at @s run tp @a[tag=zs_tp,limit=1] ~ ~ ~
tag @s remove zs_tp

# Sorteia um número em #r zs_tmp (use depois: scoreboard players operation #r zs_tmp %= #100 zs_tmp).
summon minecraft:marker ~ ~ ~ {Tags:["zs_rng"]}
execute store result score #r zs_tmp run data get entity @e[type=minecraft:marker,tag=zs_rng,limit=1] UUID[0]
kill @e[type=minecraft:marker,tag=zs_rng]

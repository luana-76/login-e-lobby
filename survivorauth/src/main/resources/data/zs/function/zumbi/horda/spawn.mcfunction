summon minecraft:zombie ~ ~ ~ {Tags:["zs_hnova","zs_horda_z"]}
scoreboard players remove #n zs_tmp 1
execute if score #n zs_tmp matches 1.. run function zs:zumbi/horda/spawn

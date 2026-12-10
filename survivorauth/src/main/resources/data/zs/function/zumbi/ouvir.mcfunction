# Global, por segundo: zumbis enxergam de 24 blocos e ouvem quem corre de até 48 blocos.
execute as @e[type=#zs:zumbis,tag=zs_z] run attribute @s minecraft:generic.follow_range modifier remove zs:ruido
execute as @a[tag=zs_barulho] at @s as @e[type=#zs:zumbis,tag=zs_z,distance=..48] run attribute @s minecraft:generic.follow_range modifier add zs:ruido 24 add_value

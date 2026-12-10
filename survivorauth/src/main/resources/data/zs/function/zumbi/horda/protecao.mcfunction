# Por jogador, a cada segundo. Enquanto houver zumbi de horda vivo por perto (80 blocos), só zumbi pode te matar.
tag @s remove zs_em_horda
execute if entity @e[type=#zs:zumbis,tag=zs_horda_z,distance=..80] run tag @s add zs_em_horda
execute if entity @s[tag=zs_em_horda] run function zs:zumbi/horda/blindar

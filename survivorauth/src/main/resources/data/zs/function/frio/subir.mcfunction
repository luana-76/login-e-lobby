# Soma a exposição (em quartos de ponto, zs_tmp) ao acumulador zs_fq; cada 4 quartos viram +1 de frio.
scoreboard players operation @s zs_fq += @s zs_tmp
scoreboard players operation @s zs_tmp = @s zs_fq
scoreboard players operation @s zs_tmp /= #4 zs_tmp
scoreboard players operation @s zs_frio += @s zs_tmp
scoreboard players operation @s zs_fq %= #4 zs_tmp

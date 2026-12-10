# Vida muito baixa (1 a 3 pontos): o jogador desmaia por 10 s. Depois, 120 s sem poder desmaiar de novo.
execute if score @s zs_desm matches 1.. run scoreboard players remove @s zs_desm 1
execute if score @s zs_hp matches 1..3 unless score @s zs_desm matches 1.. run function zs:saude/desmaiar

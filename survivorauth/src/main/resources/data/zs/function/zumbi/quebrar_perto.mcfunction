# Olha para o jogador mais próximo e testa o bloco à frente (altura dos pés e da cabeça).
execute facing entity @p[distance=..6,gamemode=!creative,gamemode=!spectator] feet positioned ^ ^ ^1 if block ~ ~ ~ #zs:portas run function zs:zumbi/bate_porta
execute facing entity @p[distance=..6,gamemode=!creative,gamemode=!spectator] feet positioned ^ ^1 ^1 if block ~ ~ ~ #zs:portas run function zs:zumbi/bate_porta
execute facing entity @p[distance=..6,gamemode=!creative,gamemode=!spectator] feet positioned ^ ^ ^1 if block ~ ~ ~ #zs:blocos_fracos run function zs:zumbi/bate_bloco
execute facing entity @p[distance=..6,gamemode=!creative,gamemode=!spectator] feet positioned ^ ^1 ^1 if block ~ ~ ~ #zs:blocos_fracos run function zs:zumbi/bate_bloco

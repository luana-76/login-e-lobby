scoreboard players set @s zs_doenca 120
# efeito de poção 'Intoxicação' (ícone e nome do resource pack zumbi_visual; veja gen/gerar_efeitos.py)
effect give @s minecraft:unluck 120 0 true
playsound minecraft:entity.player.burp player @s ~ ~ ~ 1 0.6
tellraw @s [{"text":"\uE002","font":"zs:icones","color":"yellow"},{"text":" "},{"text":"Você passou mal com a comida. Use soro ou antibiótico.","color":"gray"}]

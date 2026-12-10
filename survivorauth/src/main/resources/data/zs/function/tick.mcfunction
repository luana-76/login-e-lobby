execute as @a unless score @s zs_sede matches 0.. run function zs:reset
# Kit inicial: só quem ainda não recebeu (quem morre mantém a tag e renasce sem nada)
execute as @a[tag=!zs_kit] run function zs:kit_inicial
# ZMB-05/06: quem morreu vira zumbi no local da morte (antes de zerar os placares)
execute as @a[scores={zs_morte=1..}] at @s run function zs:zumbi/morto/criar
execute as @a[scores={zs_morte=1..}] run tag @s add zs_renasc
execute as @a[scores={zs_morte=1..}] run function zs:reset
execute as @a[tag=zs_renasc] unless data entity @s {Health:0.0f} run function zs:renascer/ir
execute as @a[scores={zs_tala=1..}] run function zs:saude/usar_tala
execute as @a[scores={zs_usou=1..}] run function zs:saude/usar_curativo
execute as @a if data entity @s SelectedItem{id:"minecraft:carrot_on_a_stick"} unless data entity @s SelectedItem.components."minecraft:custom_data".zs_curativo run function zs:saude/nomear_curativo
# Durante a horda: some qualquer monstro que não seja zumbi perto de quem está em horda
execute as @a[tag=zs_em_horda] at @s run tp @e[type=#zs:hostis,distance=..96] ~ -1000 ~
scoreboard players add #t zs_tick 1
execute if score #t zs_tick matches 20.. run function zs:segundo_global
# ZMB-01/04: todo zumbi novo recebe os poderes
execute as @e[type=#zs:zumbis,tag=!zs_z] run function zs:zumbi/novo
# ZMB-04: zumbis não queimam. Apaga o fogo visual todo tick (o sol reacende a cada tick; a resistência a fogo já cobre o dano)
execute as @e[type=#zs:zumbis,tag=zs_z] unless data entity @s {Fire:-1s} run data modify entity @s Fire set value -1s
execute as @a[scores={zs_larg=1..}] run function zs:hud/larg
